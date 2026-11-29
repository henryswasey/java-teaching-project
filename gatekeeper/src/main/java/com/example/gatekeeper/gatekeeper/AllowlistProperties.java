package com.example.gatekeeper.gatekeeper;

import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Spring Boot reads the "allowlist" section of the settings into these records.
@ConfigurationProperties("allowlist")
public record AllowlistProperties(List<Endpoint> endpoints) {

    public AllowlistProperties {
        // No list means nothing is allowed.
        endpoints = endpoints == null ? List.of() : List.copyOf(endpoints);
    }

    public record Endpoint(String method, String path, String tool) {

        public Endpoint {
            // Fail closed: a half written entry stops Gatekeeper from starting.
            if (isBlank(method) || isBlank(path) || isBlank(tool)) {
                throw new IllegalArgumentException("Each allowlist entry needs a method, a path and a tool.");
            }
            // Method names are case sensitive: "get" would never match a GET request.
            method = method.trim().toUpperCase(Locale.ROOT);
        }

        private static boolean isBlank(String value) {
            return value == null || value.isBlank();
        }
    }
}
