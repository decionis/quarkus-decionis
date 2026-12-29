package io.quarkiverse.decionis.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.builder.Version;
import io.quarkus.maven.dependency.Dependency;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.identity.CurrentIdentityAssociation;
import io.quarkus.test.QuarkusExtensionTest;

/** With Quarkus Security: the caller is the actor, and one it refuses never reaches the authority. */
class CallerTest {
    static final StandInAuthority AUTHORITY = new StandInAuthority();

    @RegisterExtension
    static final QuarkusExtensionTest APP = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClasses(Payouts.class, StandInAuthority.class, TestIdentity.class))
            .setForcedDependencies(List.of(Dependency.of("io.quarkus", "quarkus-security", Version.getVersion())))
            .overrideConfigKey("quarkus.decionis.api-key", "synthetic-key")
            .overrideConfigKey("quarkus.decionis.base-url", AUTHORITY.url())
            .overrideConfigKey("quarkus.decionis.tenant-id", "6f1d2c4e-0a8b-4c3d-9e7f-1a2b3c4d5e6f")
            .overrideConfigKey("quarkus.decionis.actor-id", "loan-desk")
            .overrideConfigKey("quarkus.decionis.max-retries", "0");

    @Inject
    Payouts payouts;

    @Inject
    CurrentIdentityAssociation association;

    @ConfigProperty(name = "quarkus.decionis.base-url")
    String url;

    @BeforeEach
    void reset() {
        payouts.reset();
        StandInAuthority.reset(url);
    }

    @AfterAll
    static void stop() {
        AUTHORITY.stop();
    }

    @Test
    @ActivateRequestContext
    void theAuthenticatedCallerIsTheActor() {
        association.setIdentity(new TestIdentity("ada", false, Set.of("teller")));
        assertEquals("paid", payouts.disburseAsTeller(BigDecimal.TEN));
        assertActor("ada", "PRINCIPAL");
    }

    @Test
    @ActivateRequestContext
    void anAnonymousCallerLeavesTheApplicationAsTheActor() {
        association.setIdentity(new TestIdentity("", true, Set.of()));
        payouts.disburse("L-1", BigDecimal.TEN, null);
        assertActor("loan-desk", "SERVICE");
    }

    @Test
    void outsideARequestTheApplicationIsTheActor() {
        payouts.disburse("L-1", BigDecimal.TEN, null);
        assertActor("loan-desk", "SERVICE");
    }

    @Test
    @ActivateRequestContext
    void aCallerWithNoNameIsRefused() {
        association.setIdentity(new TestIdentity(" ", false, Set.of()));
        assertThrows(IllegalStateException.class, () -> payouts.disburse("L-1", BigDecimal.TEN, null));
        assertEquals(0, payouts.runs());
    }

    @Test
    @ActivateRequestContext
    void aCallerQuarkusSecurityRefusesNeverReachesTheAuthority() {
        association.setIdentity(new TestIdentity("bob", false, Set.of()));
        assertThrows(ForbiddenException.class, () -> payouts.disburseAsTeller(BigDecimal.TEN));
        assertEquals(0, payouts.runs());
        assertTrue(StandInAuthority.last(url).isNull());
    }

    private void assertActor(String id, String type) {
        JsonNode context = StandInAuthority.last(url).get("context");
        assertEquals(id, context.at("/actor/id").asText());
        assertEquals(type, context.at("/actor/type").asText());
        assertEquals("loan-desk", context.get("application").asText());
    }
}
