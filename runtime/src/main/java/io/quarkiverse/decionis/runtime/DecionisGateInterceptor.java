package io.quarkiverse.decionis.runtime;

import java.lang.reflect.Method;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

import com.decionis.DecionisBlockedException;
import com.decionis.DecionisClient;
import com.decionis.DecionisExecutionResult;
import com.decionis.DecisionRequest;

/** Asks before a {@link DecionisGate} method runs, and runs it at most once on the answer. */
@DecionisGate(action = "")
@Interceptor
@Priority(Interceptor.Priority.PLATFORM_BEFORE + 300)
public class DecionisGateInterceptor {
    @Inject
    DecionisConfig config;

    // Resolved on the call, so an application that is not configured fails the call, not startup.
    @Inject
    jakarta.enterprise.inject.Instance<DecionisClient> client;

    @AroundInvoke
    Object gate(InvocationContext context) throws Exception {
        Method method = context.getMethod();
        DecionisGate gate = binding(method);
        DecisionRequest request = DecionisRequests.fromInvocation(config, method, context.getParameters(), gate);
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
