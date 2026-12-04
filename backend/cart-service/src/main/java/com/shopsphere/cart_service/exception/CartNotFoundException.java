
package com.shopsphere.cart_service.exception;

public class CartNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CartNotFoundException(String message) {
        super(message);
    }
}
