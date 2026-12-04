package com.shopsphere.payment_service.controller;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.shopsphere.payment_service.dto.PaymentAuthorizationRequest;
import com.shopsphere.payment_service.dto.PaymentAuthorizationResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentAuthorizationController {

    @Value("${payment.demo.enabled:false}")
    private boolean demoEnabled;

    private static final Set<String> SUPPORTED_METHODS =
            Set.of("UPI", "CARD", "NET_BANKING");

    @PostMapping("/authorize")
    public ResponseEntity<PaymentAuthorizationResponse> authorize(
            @Valid @RequestBody PaymentAuthorizationRequest request) {

        if (request.getAmount() == null
                || request.getAmount().signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount must be greater than zero"
            );
        }

        String paymentMethod = request.getPaymentMethod()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!SUPPORTED_METHODS.contains(paymentMethod)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment method"
            );
        }

        if (request.isSimulateFailure() && !demoEnabled) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Demo payment simulation is disabled"
            );
        }

        if (request.isSimulateFailure()) {
            return ResponseEntity.ok(
                    new PaymentAuthorizationResponse(
                            "DECLINED",
                            "Demo payment declined. No order was created."
                    )
            );
        }

        return ResponseEntity.ok(
                new PaymentAuthorizationResponse(
                        "AUTHORIZED",
                        "Demo payment authorization successful. Reference: "
                                + UUID.randomUUID()
                )
        );
    }
}
