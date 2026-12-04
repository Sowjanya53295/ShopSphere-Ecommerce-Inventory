
package com.shopsphere.auth_service.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import com.nimbusds.jwt.SignedJWT;

@Configuration
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${service.jwt.secret}")
    private String serviceJwtSecret;

    // Authentication Manager
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {

        return configuration.getAuthenticationManager();
    }

    // JWT Decoder
    @Bean
    public JwtDecoder jwtDecoder() {

        SecretKey customerKey = createSecretKey(jwtSecret);
        SecretKey serviceKey = createSecretKey(serviceJwtSecret);

        JwtDecoder customerDecoder = NimbusJwtDecoder
                .withSecretKey(customerKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        JwtDecoder serviceDecoder = NimbusJwtDecoder
                .withSecretKey(serviceKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        return token -> {

            try {
                SignedJWT signedJWT = SignedJWT.parse(token);

                Object tokenType = signedJWT.getJWTClaimsSet()
                        .getClaim("token_type");

                if ("service".equals(tokenType)) {

                    Jwt jwt = serviceDecoder.decode(token);

                    String issuer = jwt.getClaimAsString("iss");

                    if (!"https://shopsphere-auth-service".equals(issuer)) {
                        throw new JwtException(
                                "Invalid service token issuer"
                        );
                    }

                    if (!"service".equals(
                            jwt.getClaimAsString("token_type"))) {
                        throw new JwtException(
                                "Invalid service token type"
                        );
                    }

                    return jwt;
                }

                return customerDecoder.decode(token);

            } catch (JwtException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new JwtException(
                        "Unable to parse JWT token",
                        ex
                );
            }
        };
    }

    // Secret Key Creation
    private SecretKey createSecretKey(String secret) {

        byte[] keyBytes = Base64.getDecoder().decode(secret);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 decoded bytes"
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    // JWT Authorities Converter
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

    // Security Filter Chain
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
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().authenticated()
            )

            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                )
            );

        return http.build();
    }
}
