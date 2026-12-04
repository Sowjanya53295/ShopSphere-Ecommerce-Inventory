package com.shopsphere.payment_service.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

@Component
public class MockPaymentGateway {

    public String processPayment() {

        // Simulate a unique payment transaction reference
        return "MOCK-" + UUID.randomUUID();
    }
}