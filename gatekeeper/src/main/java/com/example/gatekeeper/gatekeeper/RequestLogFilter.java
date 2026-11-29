package com.example.gatekeeper.gatekeeper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

// @Component: Spring creates this object and uses it automatically.
// A WebFilter sees every request, including ones that match no route.
@Component
public class RequestLogFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // Run this just before the response is sent, when the status is known.
        exchange.getResponse().beforeCommit(() -> {
            log.info("method={} path={} status={}",
                    exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath().value(),
                    exchange.getResponse().getStatusCode().value());
            return Mono.empty();
        });
        // Pass the request on to the next step.
        return chain.filter(exchange);
    }
}
