package io.quarkiverse.decionis.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.decionis.DecionisBlockedException;
import com.decionis.DecisionStatus;
import com.sun.net.httpserver.HttpServer;

import io.quarkus.test.QuarkusExtensionTest;

/** A Quarkus application with the extension, asking a stand-in for hosted Decionis on loopback. */
class HostedGateTest {
    static final HttpServer AUTHORITY = authority();

    @RegisterExtension
    static final QuarkusExtensionTest APP = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClass(Disbursements.class))
            .overrideConfigKey("quarkus.decionis.api-key", "synthetic-key")
            .overrideConfigKey("quarkus.decionis.base-url", "http://127.0.0.1:" + AUTHORITY.getAddress().getPort())
            .overrideConfigKey("quarkus.decionis.tenant-id", "6f1d2c4e-0a8b-4c3d-9e7f-1a2b3c4d5e6f")
            .overrideConfigKey("quarkus.decionis.max-retries", "0");

    @Inject
    Disbursements disbursements;

    @BeforeEach
    void reset() {
        disbursements.reset();
    }

    @AfterAll
    static void stop() {
        AUTHORITY.stop(0);
    }

    @Test
    void allowRunsTheMethodOnceUnderTheDecision() {
        assertEquals("L-1009:" + DecisionStatus.ALLOW, disbursements.disburse("L-1009"));
        assertEquals(1, disbursements.runs());
    }

    @Test
    void blockNeverRunsTheMethod() {
        DecionisBlockedException blocked = assertThrows(DecionisBlockedException.class,
                () -> disbursements.disburseOverLimit("L-2001"));
        assertEquals(DecisionStatus.BLOCK, blocked.getStatus());
        assertNull(disbursements.disburseOverLimitQuietly("L-2001"));
        assertEquals(0, disbursements.runs());
    }

    private static HttpServer authority() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/protocol/evaluate-decision", exchange -> {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                byte[] response = verdict(body.contains("disburse_over_limit") ? "REJECT" : "APPROVE")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static String verdict(String outcome) {
        return """
                {"outcome":"%s","confidence":0.99,"policy_version":"loan-disbursement-v1",
                 "objective_profile":"governance_default",
                 "dossier_id":"22222222-2222-4222-8222-222222222222",
                 "evaluation_id":"33333333-3333-4333-8333-333333333333",
                 "mode":"ENFORCEMENT","fallback_to_legacy":false,
                 "governance_metrics":{"override_drift_rate":0,"governance_tension_index":0,
                   "boundary_volatility_score":0,"decision_volume_under_governance":1},
                 "idempotent_replay":false}
                """.formatted(outcome);
    }
}
