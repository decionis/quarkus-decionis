package io.quarkiverse.decionis.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.decionis.DecionisClient;
import com.decionis.authority.ExecutionAuthorityClient;
import com.decionis.authority.ExecutorRequestSigner;

import io.quarkus.arc.DefaultBean;

/** The clients {@code @DecionisGate} uses, built from {@code quarkus.decionis.*}. Replace either with your own bean. */
@Singleton
public class DecionisClients {
    @Produces
    @Singleton
    @DefaultBean
    DecionisClient decionisClient(DecionisConfig config) {
        DecionisClient.Builder builder = DecionisClient.builder()
                .apiKey(apiKey(config))
                .timeout(config.timeout())
                .maxRetries(config.maxRetries())
                .retryBackoff(config.retryBackoff())
                .tenantId(config.tenantId().orElse(null))
                .policyRefs(config.policyRefs().orElse(java.util.List.of()))
                .shadowMode(config.shadowMode())
                .enforcementMode(config.enforcementMode());
        return isLocal(config)
                ? builder.local(localUrl(config)).build()
                : builder.baseUrl(config.baseUrl()).build();
    }

    /** Grant-required execution: issue, claim, run, record a receipt. Same key and authority. */
    @Produces
    @Singleton
    @DefaultBean
    ExecutionAuthorityClient executionAuthorityClient(DecionisConfig config, Instance<ExecutorRequestSigner> signer) {
        boolean local = isLocal(config);
        return ExecutionAuthorityClient.builder()
                .apiKey(apiKey(config))
                .baseUrl(local ? localUrl(config) : config.baseUrl())
                .allowInsecureLoopback(local)
                .timeout(config.timeout())
                .requestSigner(signer.isResolvable() ? signer.get() : null)
                .build();
    }

    /** {@code quarkus.decionis.authority}: {@code hosted} by default, or {@code local}. */
    static boolean isLocal(DecionisConfig config) {
        String authority = config.authority().trim().toLowerCase(Locale.ROOT);
        if ("local".equals(authority)) {
            return true;
        }
        if ("hosted".equals(authority)) {
            return false;
        }
        throw new IllegalStateException("quarkus.decionis.authority must be hosted or local");
    }

    private static String localUrl(DecionisConfig config) {
        return config.local().url().orElseThrow(
                () -> new IllegalStateException("quarkus.decionis.local.url is required when the authority is local"));
    }

    /** In local mode a key file, when set, wins over {@code quarkus.decionis.api-key}. */
    static String apiKey(DecionisConfig config) {
        if (isLocal(config) && config.local().apiKeyFile().isPresent()) {
            String key;
            try {
                key = Files.readString(Path.of(config.local().apiKeyFile().get()), StandardCharsets.UTF_8).strip();
            } catch (IOException ex) {
                throw new IllegalStateException("quarkus.decionis.local.api-key-file cannot be read", ex);
            }
            if (key.isEmpty()) {
                throw new IllegalStateException("quarkus.decionis.local.api-key-file is empty");
            }
            return key;
        }
        return config.apiKey().filter(key -> !key.isBlank()).orElseThrow(() -> new IllegalStateException(
                "Set quarkus.decionis.api-key, or quarkus.decionis.authority=local with quarkus.decionis.local.url"));
    }
}
