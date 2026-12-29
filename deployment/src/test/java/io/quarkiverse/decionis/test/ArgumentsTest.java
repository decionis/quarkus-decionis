package io.quarkiverse.decionis.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.decionis.DecionisBlockedException;
import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.test.QuarkusExtensionTest;

/** The policy decides on the marked arguments, and an unmarked one never leaves the application. */
class ArgumentsTest {
    static final StandInAuthority AUTHORITY = new StandInAuthority();

    @RegisterExtension
    static final QuarkusExtensionTest APP = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClasses(Payouts.class, StandInAuthority.class))
            .overrideConfigKey("quarkus.decionis.api-key", "synthetic-key")
            .overrideConfigKey("quarkus.decionis.base-url", AUTHORITY.url())
            .overrideConfigKey("quarkus.decionis.tenant-id", "6f1d2c4e-0a8b-4c3d-9e7f-1a2b3c4d5e6f")
            .overrideConfigKey("quarkus.decionis.max-retries", "0");

    @Inject
    Payouts payouts;

    @ConfigProperty(name = "quarkus.decionis.base-url")
    String url;

    @BeforeEach
    void reset() {
        payouts.reset();
    }

    @AfterAll
    static void stop() {
        AUTHORITY.stop();
    }

    @Test
    void theAmountDecides() {
        assertEquals("L-1", payouts.disburse("L-1", new BigDecimal("9500.50"), "a private note"));
        assertThrows(DecionisBlockedException.class,
                () -> payouts.disburse("L-1", new BigDecimal("10000.01"), "a private note"));
        assertEquals(1, payouts.runs());
    }

    @Test
    void anAbsentAmountIsSentAsNull() {
        assertThrows(DecionisBlockedException.class, () -> payouts.disburse("L-1", null, null));
        assertTrue(StandInAuthority.last(url).at("/context/action/amount").isNull());
        assertEquals(0, payouts.runs());
    }

    @Test
    void withoutASecurityExtensionTheApplicationIsTheActor() {
        payouts.disburse("L-1", BigDecimal.ONE, null);
        JsonNode sent = StandInAuthority.last(url);
        assertEquals("quarkus-application", sent.at("/context/actor/id").asText());
        assertEquals("SERVICE", sent.at("/context/actor/type").asText());
    }

    @Test
    void onlyMarkedArgumentsAreSent() {
        payouts.disburse("L-7", new BigDecimal("12.5"), "a private note");
        JsonNode sent = StandInAuthority.last(url);
        assertEquals("L-7", sent.at("/context/action/loan_id").asText());
        assertEquals(12.5, sent.at("/amount").asDouble());
        assertFalse(sent.toString().contains("private note"), sent.toString());
    }
}
