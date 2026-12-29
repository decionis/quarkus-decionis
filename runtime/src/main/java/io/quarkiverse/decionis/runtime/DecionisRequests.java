package io.quarkiverse.decionis.runtime;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.decionis.Action;
import com.decionis.Actor;
import com.decionis.DecisionRequest;
import com.fasterxml.jackson.databind.node.NullNode;

/** Builds the request a gated call asks with: the action, who asks, and only the marked arguments. */
final class DecionisRequests {
    private DecionisRequests() {
    }

    static DecisionRequest fromInvocation(DecionisConfig config, Method method, Object[] args, DecionisGate gate,
            Optional<String> caller) {
        String tenantId = gate.tenantId().isBlank() ? config.tenantId().orElse(null) : gate.tenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("quarkus.decionis.tenant-id (or @DecionisGate tenantId) is required");
        }
        List<String> policyRefs = new ArrayList<>(config.policyRefs().orElse(List.of()));
        if (!gate.policy().isBlank()) {
            policyRefs.add(gate.policy());
        }
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("class", method.getDeclaringClass().getName());
        context.put("method", method.getName());
        context.put("argument_count", args == null ? 0 : args.length);
        context.put("source", "quarkus_cdi");
        context.put("application", config.actorId());
        return DecisionRequest.builder()
                .tenantId(tenantId)
                .actor(caller.map(name -> Actor.of(name, "PRINCIPAL")).orElseGet(() -> Actor.service(config.actorId())))
                .action(action(method, args, gate))
                .context(context)
                .policyRefs(policyRefs)
                .shadowMode(config.shadowMode() || gate.shadow())
                .enforcementMode(gate.shadow() ? "shadow" : config.enforcementMode())
                .build();
    }

    /** The action and its marked arguments. The build has already refused reserved and repeated names. */
    private static Action action(Method method, Object[] args, DecionisGate gate) {
        Action action = Action.of(gate.action());
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            DecionisArgument argument = parameters[i].getAnnotation(DecionisArgument.class);
            if (argument != null) {
                // The request refuses a Java null, and leaving the name out would hide it from the policy.
                action.put(argument.value(), args[i] == null ? NullNode.getInstance() : args[i]);
            }
        }
        return action;
    }
}
