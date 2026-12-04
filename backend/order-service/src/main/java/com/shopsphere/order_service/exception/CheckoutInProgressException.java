
package com.shopsphere.order_service.exception;

public class CheckoutInProgressException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public CheckoutInProgressException(String message) {
        super(message);
    }
}
