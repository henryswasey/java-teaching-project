package com.example.gatekeeper.gatekeeper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

// How tokens are signed (encoder) and checked (decoder).
@Configuration
public class JwtConfig {

    // The shared secret comes from an environment variable and is never stored in code.
    @Bean
    SecretKey jwtKey(@Value("${GATEKEEPER_JWT_SECRET:}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        // Fail closed: refuse to start without a strong enough secret.
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "Set the GATEKEEPER_JWT_SECRET environment variable to at least 32 characters.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey));
    }

    @Bean
    ReactiveJwtDecoder jwtDecoder(SecretKey jwtKey) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withSecretKey(jwtKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // The decoder checks the signature. These validators check the contents.
        // The defaults reject expired tokens, allowing 60 seconds of clock difference.
        // They do not insist that "exp" exists, so we add that rule ourselves.
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(),
                new JwtClaimValidator<Instant>("exp", Objects::nonNull)));
        return decoder;
    }
}
