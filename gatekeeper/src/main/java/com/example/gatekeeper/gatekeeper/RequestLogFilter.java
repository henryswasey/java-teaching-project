package com.example.gatekeeper.gatekeeper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

// @Component: Spring creates this object and uses it automatically.
// A WebFilter sees every request, including ones that match no route.
@Component
// Run first. Otherwise security would reject a request before we could log it.
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter implements WebFilter {

    // Names of notes that other code attaches to a request for this log.
    static final String USER = "gatekeeper.user";
    static final String BLOCK_REASON = "gatekeeper.blockReason";

    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // Run this just before the response is sent, when the outcome is known.
        // The time of each entry is added by the logging system.
        exchange.getResponse().beforeCommit(() -> {
            String reason = exchange.getAttribute(BLOCK_REASON);
            log.info("user={} method={} path={} status={} decision={} reason=\"{}\"",
                    exchange.getAttributeOrDefault(USER, "anonymous"),
                    exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath().value(),
                    exchange.getResponse().getStatusCode().value(),
                    reason == null ? "allowed" : "blocked",
                    reason == null ? "-" : reason);
            return Mono.empty();
        });
        // Pass the request on to the next step.
        return chain.filter(exchange);
    }
}
