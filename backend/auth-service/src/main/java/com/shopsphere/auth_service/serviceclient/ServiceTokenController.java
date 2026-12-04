
package com.shopsphere.auth_service.serviceclient;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class ServiceTokenController {

    private final ServiceClientService serviceClientService;

    public ServiceTokenController(
            ServiceClientService serviceClientService) {
        this.serviceClientService = serviceClientService;
    }

    @PostMapping("/service-token")
    public ResponseEntity<ServiceTokenResponse> generateServiceToken(
            @Valid @RequestBody ServiceTokenRequest request) {

        ServiceTokenResponse response =
                serviceClientService.authenticate(request);

        return ResponseEntity.ok(response);
    }
}
