package io.quarkiverse.decionis.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.enterprise.util.Nonbinding;
import jakarta.interceptor.InterceptorBinding;

/**
 * Runs the method only within the signing authority your policy gives the agent. Before the method
 * runs, Decionis (or a local AgentSafe authority) answers ALLOW, ESCALATE or BLOCK: ALLOW runs it
 * once, ESCALATE and BLOCK throw {@link com.decionis.DecionisBlockedException}, and no answer
 * throws {@link com.decionis.DecionisException}. The method never runs without an answer.
 */
@InterceptorBinding
@Target({ ElementType.METHOD, ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
public @interface DecionisGate {
    /** The action the agent asks to take, such as {@code disburse_loan}. */
    @Nonbinding
    String action();

    /** A policy reference added to {@code quarkus.decionis.policy-refs} for this action. */
    @Nonbinding
    String policy() default "";

    /** The tenant (a UUID); {@code quarkus.decionis.tenant-id} when empty. */
    @Nonbinding
    String tenantId() default "";

    /** Ask for a verdict but run the method whatever it is. */
    @Nonbinding
    boolean shadow() default false;

    /** What a BLOCK or ESCALATE does to the caller. */
    @Nonbinding
    DecionisBlockMode onBlock() default DecionisBlockMode.THROW_EXCEPTION;
}
