package io.quarkiverse.decionis.runtime;

import java.util.Optional;

import com.decionis.DecisionResponse;

/** The decision a gated method runs under, readable from inside the method. */
public final class DecionisDecisionContext {
    private static final ThreadLocal<DecisionResponse> CURRENT = new ThreadLocal<>();

    private DecionisDecisionContext() {
    }

    /** The decision for the gated method running on this thread, if any. */
    public static Optional<DecisionResponse> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    static void set(DecisionResponse decision) {
        CURRENT.set(decision);
    }

    static void clear() {
        CURRENT.remove();
    }
}
