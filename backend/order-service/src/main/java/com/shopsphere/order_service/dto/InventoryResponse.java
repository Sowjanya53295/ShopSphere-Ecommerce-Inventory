
package com.shopsphere.order_service.dto;

public class InventoryResponse {

    private Long id;
    private Long productId;
    private Integer availableQuantity;

    public InventoryResponse() {
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getAvailableQuantity() {
        return availableQuantity;
    }
}
