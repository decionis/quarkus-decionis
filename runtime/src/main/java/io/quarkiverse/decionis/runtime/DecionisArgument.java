package io.quarkiverse.decionis.runtime;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Sends this argument of a {@link DecionisGate} method to the authority, so the policy can decide on
 * its value. An argument without this annotation never leaves the application.
 *
 * <p>
 * Use it on strings, numbers and booleans. An object is sent whole, as JSON, so prefer marking the
 * one value the policy needs. A {@code null} is sent as an explicit null.
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface DecionisArgument {
    /** The name the policy reads, such as {@code amount}. Not {@code type}, {@code org_id} or {@code orgId}. */
    String value();
}
