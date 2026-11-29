package com.example.gatekeeper.gatekeeper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.reactive.server.WebTestClient;

// The path used here is not on the allowlist, so no tool service is needed:
// 401 means "token rejected", and 403 means "token accepted, then blocked by the allowlist".
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class TokenSecurityTests {

    private static final String PROBE = "/probe";

    @LocalServerPort
    private int port;

    @Autowired
    private JwtEncoder encoder;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    private WebTestClient.ResponseSpec login(String username) {
        return client.post().uri("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", username))
                .exchange();
    }

    private String tokenFor(String username) {
        return login(username).expectStatus().isOk()
                .expectBody(LoginController.LoginResponse.class)
                .returnResult().getResponseBody().token();
    }

    private WebTestClient.ResponseSpec callWith(String token) {
        return client.get().uri(PROBE).headers(headers -> headers.setBearerAuth(token)).exchange();
    }

    // The middle part of a JWT is only encoded, not encrypted, so anyone can read it.
    private static String payloadOf(String token) {
        return new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
    }

    private static String sign(JwtEncoder with, JwtClaimsSet claims) {
        return with.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void aValidTokenGetsPastSecurity() {
        callWith(tokenFor("agent-alpha")).expectStatus().isForbidden();
    }

    @Test
    void noTokenIs401AndStillLogged(CapturedOutput output) {
        client.get().uri(PROBE).exchange().expectStatus().isUnauthorized();
        assertThat(output).contains("user=anonymous method=GET path=/probe status=401 decision=blocked");
    }

    @Test
    void anAlteredPayloadIs401(CapturedOutput output) {
        String[] parts = tokenFor("agent-alpha").split("\\.");
        // Give the agent another account, keeping the original signature.
        String forged = payloadOf(String.join(".", parts)).replace("acct-100", "acct-999");
        parts[1] = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(forged.getBytes(StandardCharsets.UTF_8));

        callWith(String.join(".", parts)).expectStatus().isUnauthorized();
        assertThat(output).contains("status=401 decision=blocked reason=\"Failed to validate the token\"");
    }

    @Test
    void anExpiredTokenIs401(CapturedOutput output) {
        callWith(tokenFor("agent-expired")).expectStatus().isUnauthorized();
        assertThat(output).contains("Jwt expired at");
    }

    @Test
    void aTokenWithNoExpiryIs401() {
        String token = sign(encoder, JwtClaimsSet.builder().subject("agent-alpha").issuedAt(Instant.now()).build());
        callWith(token).expectStatus().isUnauthorized();
    }

    @Test
    void aTokenSignedWithAnotherSecretIs401() {
        JwtEncoder stranger = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "a-different-secret-of-at-least-32-bytes".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        String token = sign(stranger, JwtClaimsSet.builder().subject("agent-alpha")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build());
        callWith(token).expectStatus().isUnauthorized();
    }

    @Test
    void theTokenCarriesTheExpectedClaims() {
        assertThat(payloadOf(tokenFor("agent-alpha")))
                .contains("\"sub\":\"agent-alpha\"", "\"accountId\":\"acct-100\"", "read_runbook", "\"exp\":");
    }

    @Test
    void theAcquiredAgentGetsAValidTokenWithNoAccountId() {
        String token = tokenFor("agent-acquired");
        assertThat(payloadOf(token)).doesNotContain("accountId");
        callWith(token).expectStatus().isForbidden();
    }

    @Test
    void anUnknownUserIs401() {
        login("nobody").expectStatus().isUnauthorized();
    }

    @Test
    void theLogNamesTheCaller(CapturedOutput output) {
        callWith(tokenFor("agent-alpha")).expectStatus().isForbidden();
        assertThat(output).contains("user=agent-alpha method=GET path=/probe status=403 decision=blocked");
    }

    @Test
    void refusesToStartWithoutAStrongSecret() {
        assertThatThrownBy(() -> new JwtConfig().jwtKey("")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtConfig().jwtKey("too-short")).isInstanceOf(IllegalStateException.class);
    }
}
