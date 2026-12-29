package io.quarkiverse.decionis.test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.PrintWriter;
import java.io.StringWriter;

import jakarta.enterprise.context.ApplicationScoped;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.decionis.runtime.DecionisArgument;
import io.quarkiverse.decionis.runtime.DecionisGate;
import io.quarkus.test.QuarkusExtensionTest;

/** Names that would replace a request field, repeat, or be ignored fail the build. */
class InvalidArgumentsTest {
    @RegisterExtension
    static final QuarkusExtensionTest APP = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClass(Invalid.class))
            .assertException(failure -> {
                StringWriter text = new StringWriter();
                failure.printStackTrace(new PrintWriter(text));
                for (String expected : new String[] { "\"org_id\"", "\"amount\" is used twice",
                        "ungated does nothing without @DecionisGate" }) {
                    assertTrue(text.toString().contains(expected), expected + " in " + text);
                }
            });

    @Test
    void theBuildFails() {
        fail("the application must not start");
    }

    @ApplicationScoped
    public static class Invalid {
        @DecionisGate(action = "a")
        public void reserved(@DecionisArgument("org_id") String org) {
        }

        @DecionisGate(action = "b")
        public void repeated(@DecionisArgument("amount") int first, @DecionisArgument("amount") int second) {
        }

        public void ungated(@DecionisArgument("amount") int amount) {
        }
    }
}
