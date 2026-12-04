
package com.shopsphere.inventory_service.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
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
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${service.jwt.secret}")
    private String serviceJwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Bean
    public SecretKey jwtSecretKey() {
        return createSecretKey(jwtSecret, "Customer JWT");
    }

    @Bean
    public SecretKey serviceJwtSecretKey() {
        return createSecretKey(serviceJwtSecret, "Service JWT");
    }

    private SecretKey createSecretKey(String secret, String name) {

        byte[] keyBytes;

        try {
            keyBytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    name + " secret must be valid Base64",
                    exception
            );
        }

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    name + " secret must contain at least 32 decoded bytes"
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSecretKey,
            SecretKey serviceJwtSecretKey) {

        NimbusJwtDecoder customerDecoder = NimbusJwtDecoder
                .withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        NimbusJwtDecoder serviceDecoder = NimbusJwtDecoder
                .withSecretKey(serviceJwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> serviceTokenValidator =
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(
                                "https://shopsphere-auth-service"
                        ),
                        jwt -> "service".equals(
                                jwt.getClaimAsString("token_type")
                        )
                                ? OAuth2TokenValidatorResult.success()
                                : OAuth2TokenValidatorResult.failure(
                                        new OAuth2Error(
                                                "invalid_token",
                                                "Invalid service token type",
                                                null
                                        )
                                )
                );

        serviceDecoder.setJwtValidator(serviceTokenValidator);

        /*
         * The unverified token_type claim is used only to select
         * the decoder. The selected decoder validates the signature.
         */
        return token -> {

            try {
                String[] parts = token.split("\\.");

                if (parts.length != 3) {
                    throw new JwtException("Malformed JWT");
                }

                byte[] payloadBytes = Base64.getUrlDecoder()
                        .decode(parts[1]);

                JsonNode payload = objectMapper.readTree(payloadBytes);

                String tokenType = payload.path("token_type").asText("");

                if ("service".equals(tokenType)) {
                    return serviceDecoder.decode(token);
                }

                return customerDecoder.decode(token);

            } catch (JwtException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new JwtException("Unable to decode JWT", exception);
            }
        };
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        return converter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth

                .requestMatchers("/actuator/health").permitAll()

                // Only ADMIN can view inventory transaction history
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/inventory/transactions/**"
                ).hasRole("ADMIN")

                // Public inventory GET requests
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/inventory/**"
                ).permitAll()

                // Only ADMIN can initialize inventory
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/inventory/product/*/initialize"
                ).hasRole("ADMIN")

                // Order Service and ADMIN can reserve stock
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/inventory/stock/reserve/**"
                ).hasAnyRole("ORDER_SERVICE", "ADMIN")

                // Order Service and ADMIN can reduce physical stock
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/inventory/stock/reduce/**"
                ).hasAnyRole("ORDER_SERVICE", "ADMIN")

                // Order Service and ADMIN can restore stock
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/inventory/stock/restore/**"
                ).hasAnyRole("ORDER_SERVICE", "ADMIN")

                // Order Service and ADMIN can fulfill reserved stock
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/inventory/stock/fulfill/**"
                ).hasAnyRole("ORDER_SERVICE", "ADMIN")

                // Only ADMIN can add stock or modify other inventory data
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/inventory/**"
                ).hasRole("ADMIN")

                // All other requests require authentication
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(
                    jwtAuthenticationConverter
                ))
            );

        return http.build();
    }
}
