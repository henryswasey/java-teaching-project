package com.example.gatekeeper.gatekeeper;

import java.security.Principal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.web.server.BearerTokenServerAuthenticationEntryPoint;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.web.server.WebFilter;

import tools.jackson.databind.json.JsonMapper;

// Who gets in.
@Configuration
@EnableConfigurationProperties(AllowlistProperties.class)
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http, AllowlistProperties allowlist, JsonMapper json) {
        // Runs when a caller is not authenticated: note why for the log,
        // then send the standard 401 response.
        ServerAuthenticationEntryPoint standard401 = new BearerTokenServerAuthenticationEntryPoint();
        ServerAuthenticationEntryPoint logged401 = (exchange, error) -> {
            exchange.getAttributes().put(RequestLogFilter.BLOCK_REASON, error.getMessage());
            return standard401.commence(exchange, error);
        };

        // Remembers who the caller is, so the request log can include it.
        WebFilter rememberUser = (exchange, chain) -> ReactiveSecurityContextHolder.getContext()
                .map(context -> context.getAuthentication())
                .map(Principal::getName)
                .doOnNext(user -> exchange.getAttributes().put(RequestLogFilter.USER, user))
                .then(chain.filter(exchange));

        return http
                // CSRF attacks abuse logins that a browser sends automatically, such as cookies.
                // We use bearer tokens, which a browser does not attach by itself.
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(rules -> rules
                        // Anyone may ask to log in. Everything else needs a valid token.
                        .pathMatchers(HttpMethod.POST, "/login").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(server -> server
                        .authenticationEntryPoint(logged401)
                        .jwt(Customizer.withDefaults()))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(logged401))
                .addFilterBefore(rememberUser, SecurityWebFiltersOrder.AUTHORIZATION)
                // After the token check: apply the allowlist.
                .addFilterAfter(new AllowlistFilter(allowlist, json), SecurityWebFiltersOrder.AUTHORIZATION)
                .build();
    }
}
