package io.quarkiverse.decionis.runtime;

import java.lang.reflect.Method;
import java.util.Optional;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

import com.decionis.DecionisBlockedException;
import com.decionis.DecionisClient;
import com.decionis.DecionisExecutionResult;
import com.decionis.DecisionRequest;

import io.quarkus.arc.Arc;
import io.quarkus.security.identity.SecurityIdentity;

/**
 * Asks before a {@link DecionisGate} method runs, and runs it at most once on the answer. It comes
 * after the Quarkus Security interceptors, so a caller they refuse never reaches the authority.
 */
@DecionisGate(action = "")
@Interceptor
@Priority(Interceptor.Priority.PLATFORM_BEFORE + 300)
public class DecionisGateInterceptor {
    @Inject
    DecionisConfig config;

    // Resolved on the call, so an application that is not configured fails the call, not startup.
    @Inject
    jakarta.enterprise.inject.Instance<DecionisClient> client;

    // Resolvable only when the application has a Quarkus security extension.
    @Inject
    jakarta.enterprise.inject.Instance<SecurityIdentity> identity;

    @AroundInvoke
    Object gate(InvocationContext context) throws Exception {
        Method method = context.getMethod();
        DecionisGate gate = binding(method);
        DecisionRequest request = DecionisRequests.fromInvocation(config, method, context.getParameters(), gate,
                caller());
        try {
            DecionisExecutionResult<Object> execution = client.get().enforce(request, gate.shadow(), decision -> {
                DecionisDecisionContext.set(decision);
                try {
                    return context.proceed();
                } catch (Exception ex) {
                    throw new ProceedingFailure(ex);
                } finally {
                    DecionisDecisionContext.clear();
                }
            });
            return execution.getResult();
        } catch (DecionisBlockedException ex) {
            if (gate.onBlock() == DecionisBlockMode.RETURN_NULL) {
                return null;
            }
            throw ex;
        } catch (ProceedingFailure ex) {
            throw ex.getCause();
        }
    }

    /** The authenticated caller's name, or empty when there is none to name. */
    private Optional<String> caller() {
        if (!config.actorFromIdentity() || !identity.isResolvable()
                || !Arc.container().requestContext().isActive()) {
            return Optional.empty();
        }
        SecurityIdentity current = identity.get();
        if (current.isAnonymous()) {
            return Optional.empty();
        }
        String name = current.getPrincipal().getName();
        if (name == null || name.isBlank()) {
            throw new IllegalStateException(
                    "The authenticated caller has no principal name, so @DecionisGate cannot say who asks");
        }
        return Optional.of(name);
    }

    private static DecionisGate binding(Method method) {
        DecionisGate gate = method.getAnnotation(DecionisGate.class);
        return gate != null ? gate : method.getDeclaringClass().getAnnotation(DecionisGate.class);
    }

    /** Carries the method's own exception through the client's callback unchanged. */
    private static final class ProceedingFailure extends RuntimeException {
        private ProceedingFailure(Exception cause) {
            super(cause);
        }

        @Override
        public synchronized Exception getCause() {
            return (Exception) super.getCause();
        }
    }
}
