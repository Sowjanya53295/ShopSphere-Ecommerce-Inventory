
package com.shopsphere.auth_service.serviceclient;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class ServiceClientService {

    private final ServiceClientRepository serviceClientRepository;
    private final PasswordEncoder passwordEncoder;
    private final ServiceJwtService serviceJwtService;

    @Value("${service.jwt.expiration}")
    private long expirationMillis;

    public ServiceClientService(
            ServiceClientRepository serviceClientRepository,
            PasswordEncoder passwordEncoder,
            ServiceJwtService serviceJwtService) {

        this.serviceClientRepository = serviceClientRepository;
        this.passwordEncoder = passwordEncoder;
        this.serviceJwtService = serviceJwtService;
    }

    public ServiceTokenResponse authenticate(ServiceTokenRequest request) {

        ServiceClient client = serviceClientRepository
                .findByClientId(request.getClientId())
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid client credentials"
                        )
                );

        if (!client.isEnabled()) {
            throw new BadCredentialsException(
                    "Invalid client credentials"
            );
        }

        if (!passwordEncoder.matches(
                request.getClientSecret(),
                client.getClientSecret())) {

            throw new BadCredentialsException(
                    "Invalid client credentials"
            );
        }

        String token = serviceJwtService.generateServiceToken(
                client.getClientId(),
                client.getRole()
        );

        long expiresInSeconds = expirationMillis / 1000;

        return new ServiceTokenResponse(
                token,
                "Bearer",
                expiresInSeconds
        );
    }
}
