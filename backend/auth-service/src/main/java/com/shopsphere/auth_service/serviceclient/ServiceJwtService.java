
package com.shopsphere.auth_service.serviceclient;

import java.util.Date;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;

@Service
public class ServiceJwtService {

    @Value("${service.jwt.secret}")
    private String serviceJwtSecret;

    @Value("${service.jwt.expiration}")
    private long expiration;

    private SecretKey getSigningKey() {

        byte[] keyBytes =
                Base64.getDecoder().decode(serviceJwtSecret);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "Service JWT secret must contain at least 32 decoded bytes"
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    public String generateServiceToken(
            String clientId,
            String role) {

        long currentTime = System.currentTimeMillis();

        return Jwts.builder()
                .subject(clientId)
                .issuer("https://shopsphere-auth-service")
                .claim("role", role)
                .claim("token_type", "service")
                .issuedAt(new Date(currentTime))
                .expiration(new Date(currentTime + expiration))
                .signWith(getSigningKey())
                .compact();
    }
}
