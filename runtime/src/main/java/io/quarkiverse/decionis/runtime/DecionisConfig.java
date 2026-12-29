package io.quarkiverse.decionis.runtime;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/** Where {@code @DecionisGate} asks, and what it asks with. */
@ConfigMapping(prefix = "quarkus.decionis")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface DecionisConfig {
    /**
     * Who answers: {@code hosted} (Decionis) or {@code local} (an AgentSafe authority you run).
     * Any other value stops the gate.
     */
    @WithDefault("hosted")
    String authority();

    /** The Decionis API key. In local mode, {@code local.api-key-file} wins when it is set. */
    Optional<String> apiKey();

    /** The hosted Decionis address. */
    @WithDefault("https://api.decionis.com")
    String baseUrl();

    /** The tenant (a UUID) every gated action belongs to, unless the annotation names one. */
    Optional<String> tenantId();

    /** Policy references sent with every gated action. */
    Optional<List<String>> policyRefs();

    /**
     * This application's id. It is the actor when there is no authenticated caller, and is always sent
     * as {@code application} in the context.
     */
    @WithDefault("quarkus-application")
    String actorId();

    /**
     * Name the authenticated caller's principal, from {@code SecurityIdentity}, as the actor. Set it to
     * {@code false} to keep principal names in the application.
     */
    @WithDefault("true")
    boolean actorFromIdentity();

    /** Ask for verdicts on every gated action but run them all. */
    @WithDefault("false")
    boolean shadowMode();

    /** The enforcement mode sent with each request. */
    @WithDefault("enforce")
    String enforcementMode();

    /** How long one call to the authority may take. */
    @WithDefault("10S")
    Duration timeout();

    /** Retries after a failed call to the authority. */
    @WithDefault("2")
    int maxRetries();

    /** The wait before the first retry. */
    @WithDefault("250MS")
    Duration retryBackoff();

    /** A local AgentSafe authority. */
    Local local();

    /** A local AgentSafe authority: https, or plain http on loopback only. */
    interface Local {
        /** The authority's address, such as {@code http://127.0.0.1:8787}. */
        Optional<String> url();

        /** A file holding the authority's API key. */
        Optional<String> apiKeyFile();
    }
}
