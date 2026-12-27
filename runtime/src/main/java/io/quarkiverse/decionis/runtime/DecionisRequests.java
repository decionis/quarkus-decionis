package io.quarkiverse.decionis.runtime;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.decionis.Action;
import com.decionis.Actor;
import com.decionis.DecisionRequest;

/** Builds the request a gated call asks with: the action, never the arguments' values. */
final class DecionisRequests {
    private DecionisRequests() {
    }

    static DecisionRequest fromInvocation(DecionisConfig config, Method method, Object[] args, DecionisGate gate) {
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
        return DecisionRequest.builder()
                .tenantId(tenantId)
                .actor(Actor.service(config.actorId()))
                .action(Action.of(gate.action()))
                .context(context)
                .policyRefs(policyRefs)
                .shadowMode(config.shadowMode() || gate.shadow())
                .enforcementMode(gate.shadow() ? "shadow" : config.enforcementMode())
                .build();
    }
}
