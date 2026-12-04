
package com.shopsphere.order_service.exception;

public class CartServiceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public CartServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
