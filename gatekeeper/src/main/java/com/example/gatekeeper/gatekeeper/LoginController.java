package com.example.gatekeeper.gatekeeper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

// MOCK LOGIN for teaching only. It asks for no password.
@RestController
public class LoginController {

    record LoginRequest(String username) {
    }

    record LoginResponse(String token) {
    }

    // accountId may be null, to simulate bad customer data.
    record TestUser(String accountId, List<String> scopes, Duration lifetime) {
    }

    private static final Map<String, TestUser> USERS = Map.of(
            // A complete, approved agent.
            "agent-alpha", new TestUser("acct-100", List.of("read_runbook", "create_ticket"), Duration.ofMinutes(15)),
            // Approved to create tickets, but not to read runbooks.
            "agent-tickets-only", new TestUser("acct-100", List.of("create_ticket"), Duration.ofMinutes(15)),
            // Imagine this agent came from an acquired company: no accountId in its data.
            "agent-acquired", new TestUser(null, List.of("read_runbook"), Duration.ofMinutes(15)),
            // Gets a token that expired an hour ago, for the bad token lab.
            "agent-expired", new TestUser("acct-100", List.of("read_runbook"), Duration.ofHours(-1)));

    private final JwtEncoder encoder;

    LoginController(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    @PostMapping("/login")
    LoginResponse login(@RequestBody LoginRequest request, ServerWebExchange exchange) {
        String username = request.username();
        TestUser user = username == null ? null : USERS.get(username);
        if (user == null) {
            exchange.getAttributes().put(RequestLogFilter.BLOCK_REASON, "Unknown user");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user");
        }

        exchange.getAttributes().put(RequestLogFilter.USER, username);

        Instant expiresAt = Instant.now().plus(user.lifetime());
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(username)
                // "issued at" must be earlier than "expires at", even for the expired user.
                .issuedAt(expiresAt.minus(Duration.ofMinutes(15)))
                .expiresAt(expiresAt)
                .claim("scopes", user.scopes());
        if (user.accountId() != null) {
            claims.claim("accountId", user.accountId());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new LoginResponse(
                encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue());
    }
}
