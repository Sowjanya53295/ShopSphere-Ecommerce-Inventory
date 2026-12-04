
package com.shopsphere.order_service.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${service.jwt.secret}")
    private String serviceJwtSecret;

    private static final String JWT_ISSUER =
            "https://shopsphere-auth-service";

    @Bean
    public JwtDecoder jwtDecoder() {

        SecretKey customerKey = createSecretKey(jwtSecret);
        SecretKey serviceKey = createSecretKey(serviceJwtSecret);

        NimbusJwtDecoder customerDecoder = NimbusJwtDecoder
                .withSecretKey(customerKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        NimbusJwtDecoder serviceDecoder = NimbusJwtDecoder
                .withSecretKey(serviceKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        serviceDecoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(JWT_ISSUER)
        );

        return token -> {

            try {
                String[] parts = token.split("\\.");

                if (parts.length != 3) {
                    throw new JwtException("Invalid JWT format");
                }

                String payload = new String(
                        Base64.getUrlDecoder().decode(parts[1]),
                        java.nio.charset.StandardCharsets.UTF_8
                );

                com.fasterxml.jackson.databind.JsonNode claims =
                        new com.fasterxml.jackson.databind.ObjectMapper()
                                .readTree(payload);

                String tokenType = claims.has("token_type")
                        ? claims.get("token_type").asText()
                        : "";

                if ("service".equals(tokenType)) {

                    Jwt jwt = serviceDecoder.decode(token);

                    if (!"service".equals(
                            jwt.getClaimAsString("token_type"))) {
                        throw new JwtException(
                                "Invalid service token"
                        );
                    }

                    return jwt;
                }

                return customerDecoder.decode(token);

            } catch (JwtException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new JwtException(
                        "Unable to decode JWT", ex
                );
            }
        };
    }

    private SecretKey createSecretKey(String encodedSecret) {

        byte[] decodedKey;

        try {
            decodedKey = Base64.getDecoder().decode(encodedSecret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "JWT secret must be Base64 encoded", ex
            );
        }

        if (decodedKey.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 decoded bytes"
            );
        }

        return new SecretKeySpec(decodedKey, "HmacSHA256");
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return converter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                    .sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS
                    )
            )

            .authorizeHttpRequests(auth -> auth

                    .requestMatchers(
                            "/actuator/health"
                    ).permitAll()

                    // PAYMENT SERVICE ONLY
                    .requestMatchers(
                            HttpMethod.PUT,
                            "/api/orders/*/payment-confirmation"
                    ).hasRole("PAYMENT_SERVICE")

                    // ADMIN ONLY
                    .requestMatchers(
                            HttpMethod.GET,
                            "/api/orders"
                    ).hasRole("ADMIN")

                    .requestMatchers(
                            HttpMethod.PUT,
                            "/api/orders/*/status"
                    ).hasRole("ADMIN")

                    // All other endpoints require authentication
                    .anyRequest().authenticated()
            )

            .oauth2ResourceServer(oauth -> oauth
                    .jwt(jwt -> jwt
                            .jwtAuthenticationConverter(
                                    jwtAuthenticationConverter
                            )
                    )
            );

        return http.build();
    }
}
