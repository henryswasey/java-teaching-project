package com.example.gatekeeper.gatekeeper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

// Runs after the token check. It is not a @Component on purpose:
// SecurityConfig places it at the right point in the security checks.
public class AllowlistFilter implements WebFilter {

    // One allowlist entry with its path pattern prepared for matching.
    private record Rule(HttpMethod method, PathPattern path, String tool) {
    }

    private final List<Rule> rules;
    private final JsonMapper json;

    AllowlistFilter(AllowlistProperties allowlist, JsonMapper json) {
        this.rules = allowlist.endpoints().stream()
                .map(entry -> new Rule(
                        HttpMethod.valueOf(entry.method()),
                        PathPatternParser.defaultInstance.parse(entry.path()),
                        entry.tool()))
                .toList();
        this.json = json;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // The login endpoint is the one exception: callers have no token yet.
        if (HttpMethod.POST.equals(exchange.getRequest().getMethod())
                && "/login".equals(exchange.getRequest().getPath().value())) {
            return chain.filter(exchange);
        }
        return ReactiveSecurityContextHolder.getContext()
                .map(context -> Optional.ofNullable(problemWith(exchange,
                        (JwtAuthenticationToken) context.getAuthentication())))
                // No verified caller means no entry.
                .defaultIfEmpty(Optional.of("No verified caller."))
                .flatMap(problem -> problem.isPresent()
                        ? block(exchange, problem.get())
                        : chain.filter(exchange));
    }

    // Returns why the request must be blocked, or null if it may pass.
    private String problemWith(ServerWebExchange exchange, JwtAuthenticationToken caller) {
        HttpMethod method = exchange.getRequest().getMethod();
        PathContainer path = exchange.getRequest().getPath().pathWithinApplication();
        String endpoint = method + " " + path.value();

        // Question 1: is this endpoint on the list?
        Optional<Rule> rule = rules.stream()
                .filter(r -> r.method().equals(method) && r.path().matches(path))
                .findFirst();
        if (rule.isEmpty()) {
            return "Endpoint is not on the allowlist: " + endpoint;
        }

        // Question 2: is this agent approved for the tool?
        List<String> approved = caller.getToken().getClaimAsStringList("scopes");
        if (approved == null || !approved.contains(rule.get().tool())) {
            return "Agent is not approved for the tool: " + rule.get().tool();
        }
        return null;
    }

    private Mono<Void> block(ServerWebExchange exchange, String reason) {
        exchange.getAttributes().put(RequestLogFilter.BLOCK_REASON, reason);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 403);
        body.put("error", "Forbidden");
        body.put("message", "Blocked by Gatekeeper. " + reason);

        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(json.writeValueAsBytes(body));
        // Send the response here. The request never reaches the route.
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
