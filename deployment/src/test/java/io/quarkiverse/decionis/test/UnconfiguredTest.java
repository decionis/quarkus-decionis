package io.quarkiverse.decionis.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/** The extension added but not configured yet: the application starts, and a gated call is refused. */
class UnconfiguredTest {
    @RegisterExtension
    static final QuarkusExtensionTest APP = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClass(Disbursements.class))
            .overrideConfigKey("quarkus.decionis.tenant-id", "6f1d2c4e-0a8b-4c3d-9e7f-1a2b3c4d5e6f");

    @Inject
    Disbursements disbursements;

    @Test
    void aGatedCallIsRefusedUntilAnAuthorityIsSet() {
        IllegalStateException refused = assertThrows(IllegalStateException.class,
                () -> disbursements.disburse("L-1009"));
        assertTrue(refused.getMessage().contains("quarkus.decionis.api-key"), refused.getMessage());
        assertEquals(0, disbursements.runs());
    }
}
