package io.quarkiverse.decionis.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.decionis.DecionisException;

import io.quarkus.test.QuarkusExtensionTest;

/** A local AgentSafe authority that never answers: the gated method fails closed and never runs. */
class NoAnswerTest {
    static final Path KEY_FILE = keyFile();

    @RegisterExtension
    static final QuarkusExtensionTest APP = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClass(Disbursements.class))
            .overrideConfigKey("quarkus.decionis.authority", "local")
            .overrideConfigKey("quarkus.decionis.local.url", "http://127.0.0.1:" + closedPort())
            .overrideConfigKey("quarkus.decionis.local.api-key-file", KEY_FILE.toString())
            .overrideConfigKey("quarkus.decionis.tenant-id", "6f1d2c4e-0a8b-4c3d-9e7f-1a2b3c4d5e6f")
            .overrideConfigKey("quarkus.decionis.max-retries", "0");

    @Inject
    Disbursements disbursements;

    @Test
    void noAnswerFailsClosed() {
        assertThrows(DecionisException.class, () -> disbursements.disburse("L-1009"));
        assertEquals(0, disbursements.runs());
    }

    private static Path keyFile() {
        try {
            Path file = Files.createTempFile("decionis-authority", ".key");
            Files.writeString(file, "synthetic-authority-key", StandardCharsets.UTF_8);
            file.toFile().deleteOnExit();
            return file;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static int closedPort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
