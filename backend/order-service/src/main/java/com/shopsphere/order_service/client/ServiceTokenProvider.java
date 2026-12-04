
package com.shopsphere.order_service.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ServiceTokenProvider {

    private final RestClient authClient;
    private final String clientId;
    private final String clientSecret;

    private String cachedToken;
    private long tokenExpiryTime;

    public ServiceTokenProvider(
            @Value("${auth.service.base-url}") String authBaseUrl,
            @Value("${service.client-id}") String clientId,
            @Value("${service.client-secret}") String clientSecret) {

        this.authClient = RestClient.builder()
                .baseUrl(authBaseUrl)
                .build();

        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String getAccessToken() {

        if (cachedToken != null
                && System.currentTimeMillis() < tokenExpiryTime) {

            return cachedToken;
        }

        Map<String, Object> request = Map.of(
                "clientId", clientId,
                "clientSecret", clientSecret
        );

        Map<String, Object> response = authClient.post()
                .uri("/api/auth/service-token")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {
                });

        if (response == null
                || response.get("accessToken") == null
                || response.get("expiresIn") == null) {

            throw new IllegalStateException(
                    "Invalid service token response from Auth Service"
            );
        }

        cachedToken = response.get("accessToken").toString();

        long expiresInSeconds = Long.parseLong(
                response.get("expiresIn").toString()
        );

        if (expiresInSeconds <= 0) {
            cachedToken = null;

            throw new IllegalStateException(
                    "Invalid service token expiration from Auth Service"
            );
        }

        // Refresh 30 seconds before actual expiration.
        long refreshBuffer = Math.min(30, expiresInSeconds / 10);

        tokenExpiryTime = System.currentTimeMillis()
                + ((expiresInSeconds - refreshBuffer) * 1000);

        return cachedToken;
    }
}
