package io.quarkiverse.decionis.runtime;

/** What a gated method returns when the answer is ESCALATE or BLOCK. */
public enum DecionisBlockMode {
    /** Throw {@link com.decionis.DecionisBlockedException}, which carries the decision. */
    THROW_EXCEPTION,
    /** Return {@code null} without running the method. */
    RETURN_NULL
}
