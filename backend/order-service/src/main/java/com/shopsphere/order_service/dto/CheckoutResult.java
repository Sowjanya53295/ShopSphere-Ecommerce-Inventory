
package com.shopsphere.order_service.dto;

public record CheckoutResult(
        OrderResponse order,
        boolean replayed
) {
}
