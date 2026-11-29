package com.example.gatekeeper.gatekeeper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.filter.NettyRoutingFilter;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

// Starts Gatekeeper on a random free port, with a stand-in for the tool service.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class GatekeeperRoutingTests {

    // Every path the stand-in service receives is recorded here.
    private static final List<String> received = new CopyOnWriteArrayList<>();
    // The headers of the latest request. Header names ignore capitals.
    private static final AtomicReference<Headers> receivedHeaders = new AtomicReference<>();
    private static final HttpServer standIn = startStandIn();

    private static HttpServer startStandIn() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                received.add(exchange.getRequestURI().getPath());
                receivedHeaders.set(exchange.getRequestHeaders());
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
        receivedHeaders.set(null);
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

    // Sends a request as the given agent and expects a 403 that never reaches the service.
    private void expectBlocked(HttpMethod method, String path, String agent, String message) {
        client.method(method).uri(path)
                .headers(headers -> headers.setBearerAuth(tokenFor(agent)))
                .exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.message").isEqualTo("Blocked by Gatekeeper. " + message);
        assertThat(received).isEmpty();
    }

    @Test
    void blocksAPathThatIsNotListed() {
        expectBlocked(HttpMethod.GET, "/actuator/health", "agent-alpha",
                "Endpoint is not on the allowlist: GET /actuator/health");
    }

    // The route matches /v1/**, but a route is not permission.
    @Test
    void blocksAnUnlistedPathEvenWhenARouteMatches(CapturedOutput output) {
        expectBlocked(HttpMethod.GET, "/v1/runbooks/restart-service/history", "agent-alpha",
                "Endpoint is not on the allowlist: GET /v1/runbooks/restart-service/history");
        assertThat(output).contains("user=agent-alpha method=GET path=/v1/runbooks/restart-service/history "
                + "status=403 decision=blocked reason=\"Endpoint is not on the allowlist");
    }

    @Test
    void blocksAListedPathUsedWithAnotherMethod() {
        expectBlocked(HttpMethod.DELETE, "/v1/runbooks/restart-service", "agent-alpha",
                "Endpoint is not on the allowlist: DELETE /v1/runbooks/restart-service");
    }

    @Test
    void blocksAnAgentThatIsNotApprovedForTheTool() {
        expectBlocked(HttpMethod.GET, "/v1/runbooks/restart-service", "agent-tickets-only",
                "Agent is not approved for the tool: read_runbook");
    }

    // The token check comes first, so a stranger learns nothing about the allowlist.
    @Test
    void asksForATokenBeforeApplyingTheAllowlist() {
        client.get().uri("/not-listed").exchange().expectStatus().isUnauthorized();
        assertThat(received).isEmpty();
    }

    // Calls the allowed endpoint, with any extra headers the caller chooses to send.
    private Headers forwardedHeaders(String agent, Map<String, String> sentByCaller) {
        client.get().uri("/v1/runbooks/restart-service")
                .headers(headers -> {
                    headers.setBearerAuth(tokenFor(agent));
                    sentByCaller.forEach(headers::add);
                })
                .exchange()
                .expectStatus().isOk();
        return receivedHeaders.get();
    }

    @Test
    void addsIdentityHeadersFromTheToken() {
        Headers headers = forwardedHeaders("agent-alpha", Map.of());
        assertThat(headers.get("X-Account-Id")).containsExactly("acct-100");
        assertThat(headers.get("X-Agent-Id")).containsExactly("agent-alpha");
    }

    @Test
    void replacesIdentityHeadersSentByTheCaller() {
        Headers headers = forwardedHeaders("agent-alpha",
                Map.of("X-Account-Id", "acct-999", "x-agent-id", "someone-else"));
        assertThat(headers.get("X-Account-Id")).containsExactly("acct-100");
        assertThat(headers.get("X-Agent-Id")).containsExactly("agent-alpha");
    }

    // The important case: with no claim to put in its place, a fake header must still go.
    @Test
    void removesAFakeAccountWhenTheTokenHasNone() {
        Headers headers = forwardedHeaders("agent-acquired", Map.of("x-account-id", "acct-999"));
        assertThat(headers.get("X-Account-Id")).isNull();
        assertThat(headers.get("X-Agent-Id")).containsExactly("agent-acquired");
    }

    // The headers must be cleaned before Gateway sends the request.
    @Test
    void cleansHeadersBeforeTheRequestIsSent() {
        assertThat(new IdentityHeadersFilter().getOrder()).isLessThan(NettyRoutingFilter.ORDER);
    }

    // v2 needs both a route and an allowlist entry.
    @Test
    void forwardsVersion2Requests() {
        client.get().uri("/v2/runbooks/restart-service")
                .headers(headers -> headers.setBearerAuth(tokenFor("agent-alpha")))
                .exchange()
                .expectStatus().isOk();
        assertThat(received).containsExactly("/v2/runbooks/restart-service");
        assertThat(receivedHeaders.get().get("X-Account-Id")).containsExactly("acct-100");
    }

    // Records what the system does today, not what it should do: the service receives
    // the caller's token. Whether it should is a question for the proxy team.
    @Test
    void currentlyForwardsTheAuthorizationHeader() {
        Headers headers = forwardedHeaders("agent-alpha", Map.of());
        assertThat(headers.getFirst("Authorization")).startsWith("Bearer ");
    }

    @Test
    void acceptsAMethodWrittenInLowercase() {
        assertThat(new AllowlistProperties.Endpoint("get", "/v1/things", "read_things").method()).isEqualTo("GET");
    }

    @Test
    void refusesAHalfWrittenAllowlistEntry() {
        assertThatThrownBy(() -> new AllowlistProperties.Endpoint("GET", "/v1/things", null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
