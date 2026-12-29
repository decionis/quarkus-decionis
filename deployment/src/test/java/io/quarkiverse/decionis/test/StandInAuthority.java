package io.quarkiverse.decionis.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

/** A stand-in for hosted Decionis on loopback whose policy allows an action up to 10,000. */
final class StandInAuthority {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final List<JsonNode> requests = new CopyOnWriteArrayList<>();
    private final HttpServer server;

    StandInAuthority() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        server.createContext("/v1/protocol/evaluate-decision", exchange -> {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            requests.add(request);
            JsonNode amount = request.at("/context/action/amount");
            boolean allowed = amount.isNumber() && amount.asDouble() <= 10_000;
            byte[] response = JSON.writeValueAsBytes(JSON.createObjectNode()
                    .put("outcome", allowed ? "APPROVE" : "REJECT")
                    .put("evaluation_id", "33333333-3333-4333-8333-333333333333")
                    .put("dossier_id", "22222222-2222-4222-8222-222222222222"));
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        // The test body runs in the application's class loader, so it reads the last request over HTTP.
        server.createContext("/last", exchange -> {
            byte[] last = JSON.writeValueAsBytes(requests.isEmpty() ? null : requests.get(requests.size() - 1));
            exchange.sendResponseHeaders(200, last.length);
            exchange.getResponseBody().write(last);
            exchange.close();
        });
        server.createContext("/reset", exchange -> {
            requests.clear();
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
    }

    /** The last request asked, or a JSON null when none was. */
    static JsonNode last(String url) {
        try {
            return JSON.readTree(URI.create(url + "/last").toURL());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    static void reset(String url) {
        try (var body = URI.create(url + "/reset").toURL().openStream()) {
            body.readAllBytes();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    void stop() {
        server.stop(0);
    }
}
