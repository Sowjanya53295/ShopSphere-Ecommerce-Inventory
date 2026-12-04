
package com.shopsphere.inventory_service.audit;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory_transactions")
public class InventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "transaction_type")
    private String transactionType;

    private Integer quantity;

    private Integer previousAvailableQuantity;

    private Integer newAvailableQuantity;

    private LocalDateTime createdAt;

    public InventoryTransaction() {
    }

    // Existing constructor: preserves current inventory operations
    public InventoryTransaction(
            Long productId,
            String transactionType,
            Integer quantity,
            Integer previousAvailableQuantity,
            Integer newAvailableQuantity) {

        this(
                productId,
                null,
                transactionType,
                quantity,
                previousAvailableQuantity,
                newAvailableQuantity
        );
    }

    // New constructor: supports order-linked transactions
    public InventoryTransaction(
            Long productId,
            Long orderId,
            String transactionType,
            Integer quantity,
            Integer previousAvailableQuantity,
            Integer newAvailableQuantity) {

        this.productId = productId;
        this.orderId = orderId;
        this.transactionType = transactionType;
        this.quantity = quantity;
        this.previousAvailableQuantity = previousAvailableQuantity;
        this.newAvailableQuantity = newAvailableQuantity;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Integer getPreviousAvailableQuantity() {
        return previousAvailableQuantity;
    }

    public Integer getNewAvailableQuantity() {
        return newAvailableQuantity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
