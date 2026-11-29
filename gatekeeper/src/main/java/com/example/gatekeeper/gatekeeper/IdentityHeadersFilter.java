package com.example.gatekeeper.gatekeeper;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

// A GlobalFilter runs only for requests that Gatekeeper is about to forward.
// By then the token and the allowlist checks have already passed.
@Component
public class IdentityHeadersFilter implements GlobalFilter, Ordered {

    static final String ACCOUNT_ID = "X-Account-Id";
    static final String AGENT_ID = "X-Agent-Id";

    // Lower numbers run first. Gateway's sending step (NettyRoutingFilter) uses the
    // highest number, which is also the default, so we set ours explicitly.
    @Override
    public int getOrder() {
        return 0;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .cast(JwtAuthenticationToken.class)
                .map(caller -> withIdentity(exchange, caller))
                // No verified caller: still remove anything the caller sent.
                .defaultIfEmpty(withIdentity(exchange, null))
                .flatMap(chain::filter);
    }

    // Requests are read only, so we make a changed copy.
    private ServerWebExchange withIdentity(ServerWebExchange exchange, JwtAuthenticationToken caller) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    // Step 1, always: remove identity headers sent by the caller.
                    // Header names ignore capitals, so "x-account-id" is removed too.
                    headers.remove(ACCOUNT_ID);
                    headers.remove(AGENT_ID);
                    // Step 2: add only what the verified token says.
                    if (caller != null) {
                        String accountId = caller.getToken().getClaimAsString("accountId");
                        if (accountId != null && !accountId.isBlank()) {
                            headers.set(ACCOUNT_ID, accountId);
                        }
                        headers.set(AGENT_ID, caller.getToken().getSubject());
                    }
                })
                .build();
        return exchange.mutate().request(request).build();
    }
}
