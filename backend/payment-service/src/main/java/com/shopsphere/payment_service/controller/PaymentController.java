
package com.shopsphere.payment_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.shopsphere.payment_service.dto.PaymentRequest;
import com.shopsphere.payment_service.dto.PaymentResponse;
import com.shopsphere.payment_service.entity.Payment;
import com.shopsphere.payment_service.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // CREATE PAYMENT
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request,
            Authentication authentication,
            @RequestHeader("Authorization") String authorization) {

        String userEmail = authentication.getName();

        if (authorization == null ||
                !authorization.startsWith("Bearer ")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Bearer token is required");
        }

        String customerToken = authorization.substring(7);

        PaymentResponse response =
                paymentService.createPayment(
                        request,
                        userEmail,
                        customerToken);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // GET ALL PAYMENTS - ADMIN ONLY
    @GetMapping
    public ResponseEntity<List<Payment>> getAllPayments() {

        return ResponseEntity.ok(
                paymentService.getAllPayments());
    }

    // GET PAYMENT BY ID - OWNER OR ADMIN
    @GetMapping("/{paymentId}")
    public ResponseEntity<Payment> getPaymentById(
            @PathVariable Long paymentId,
            Authentication authentication) {

        String userEmail = authentication.getName();

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_ADMIN"));

        Payment payment =
                paymentService.getPaymentById(
                        paymentId,
                        userEmail,
                        isAdmin);

        return ResponseEntity.ok(payment);
    }

    // GET PAYMENTS BY ORDER ID - OWNER OR ADMIN
    @GetMapping("/order/{orderId}")
    public ResponseEntity<List<Payment>> getPaymentsByOrderId(
            @PathVariable Long orderId,
            Authentication authentication) {

        String userEmail = authentication.getName();

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_ADMIN"));

        List<Payment> payments =
                paymentService.getPaymentsByOrderId(
                        orderId,
                        userEmail,
                        isAdmin);

        return ResponseEntity.ok(payments);
    }
}
