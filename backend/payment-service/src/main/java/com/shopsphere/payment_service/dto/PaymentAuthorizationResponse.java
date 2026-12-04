package com.shopsphere.payment_service.dto;

public class PaymentAuthorizationResponse {

    private String authorizationStatus;
    private String message;

    public PaymentAuthorizationResponse(
            String authorizationStatus, String message) {
        this.authorizationStatus = authorizationStatus;
        this.message = message;
    }

    public String getAuthorizationStatus() {
        return authorizationStatus;
    }

    public String getMessage() {
        return message;
    }
}
