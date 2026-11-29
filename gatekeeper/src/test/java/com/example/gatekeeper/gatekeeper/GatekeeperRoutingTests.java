package com.example.gatekeeper.gatekeeper;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

// Starts Gatekeeper on a random free port, with a stand-in for the tool service.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatekeeperRoutingTests {

    // Every path the stand-in service receives is recorded here.
    private static final List<String> received = new CopyOnWriteArrayList<>();
    private static final HttpServer standIn = startStandIn();

    private static HttpServer startStandIn() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                received.add(exchange.getRequestURI().getPath());
                byte[] body = "from the stand-in".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Point Gatekeeper's route at the stand-in instead of port 8081.
    @DynamicPropertySource
    static void useStandIn(DynamicPropertyRegistry registry) {
        registry.add("TOOL_SERVICE_URL", () -> "http://127.0.0.1:" + standIn.getAddress().getPort());
    }

    @AfterAll
    static void stopStandIn() {
        standIn.stop(0);
    }

    @LocalServerPort
    private int port;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        received.clear();
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    private String tokenFor(String username) {
        return client.post().uri("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", username))
                .exchange()
                .expectStatus().isOk()
                .expectBody(LoginController.LoginResponse.class)
                .returnResult().getResponseBody().token();
    }

    @Test
    void forwardsMatchingRequests() {
        client.get().uri("/v1/runbooks/restart-service")
                .headers(headers -> headers.setBearerAuth(tokenFor("agent-alpha")))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("from the stand-in");
        assertThat(received).containsExactly("/v1/runbooks/restart-service");
    }

    @Test
    void doesNotForwardUnmatchedRequests() {
        client.get().uri("/actuator/health")
                .headers(headers -> headers.setBearerAuth(tokenFor("agent-alpha")))
                .exchange()
                .expectStatus().isNotFound();
        assertThat(received).isEmpty();
    }
}
