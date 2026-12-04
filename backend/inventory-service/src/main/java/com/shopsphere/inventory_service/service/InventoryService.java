
package com.shopsphere.inventory_service.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopsphere.inventory_service.audit.InventoryTransaction;
import com.shopsphere.inventory_service.audit.InventoryTransactionRepository;
import com.shopsphere.inventory_service.entity.Inventory;
import com.shopsphere.inventory_service.exception.ResourceNotFoundException;
import com.shopsphere.inventory_service.repository.InventoryRepository;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            InventoryTransactionRepository transactionRepository) {

        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
    }

    public List<Inventory> getAllInventory() {
        return inventoryRepository.findAll();
    }

    public Inventory getInventoryByProductId(Long productId) {
        validateProductId(productId);

        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for product ID: " + productId
                ));
    }

    @Transactional
    public Inventory initializeInventory(Long productId, Integer quantity) {
        validateProductId(productId);
        validateQuantity(quantity);

        if (inventoryRepository.findByProductId(productId).isPresent()) {
            throw new IllegalArgumentException(
                    "Inventory already exists for product ID: " + productId
            );
        }

        Inventory inventory = new Inventory(productId, quantity, quantity, 0);
        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId, "INIT", quantity, 0, quantity
        ));

        return savedInventory;
    }

    // Reserve stock for a specific order.
    @Transactional
    public Inventory reserveStock(
            Long orderId,
            Long productId,
            Integer quantity) {

        validateOrderId(orderId);
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        int outstanding = getOutstandingReservation(orderId, productId);

        if (outstanding == quantity) {
            return inventory;
        }

        if (outstanding > 0) {
            throw new IllegalArgumentException(
                    "Order already has a different outstanding reservation"
            );
        }

        if (inventory.getAvailableQuantity() < quantity) {
            throw new IllegalArgumentException(
                    "Insufficient stock. Available: "
                    + inventory.getAvailableQuantity()
            );
        }

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setAvailableQuantity(previousAvailable - quantity);
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity
        );

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                orderId,
                "RESERVE",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    // Legacy manual reservation.
    @Transactional
    public Inventory reserveStock(Long productId, Integer quantity) {
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        if (inventory.getAvailableQuantity() < quantity) {
            throw new IllegalArgumentException(
                    "Insufficient stock. Available: "
                    + inventory.getAvailableQuantity()
            );
        }

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setAvailableQuantity(previousAvailable - quantity);
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity
        );

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                "RESERVE",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    @Transactional
    public Inventory reduceStock(Long productId, Integer quantity) {
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        if (inventory.getAvailableQuantity() < quantity) {
            throw new IllegalArgumentException(
                    "Insufficient stock. Available: "
                    + inventory.getAvailableQuantity()
            );
        }

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setQuantity(inventory.getQuantity() - quantity);
        inventory.setAvailableQuantity(previousAvailable - quantity);

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                "REDUCE",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    @Transactional
    public Inventory addStock(Long productId, Integer quantity) {
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setQuantity(inventory.getQuantity() + quantity);
        inventory.setAvailableQuantity(previousAvailable + quantity);

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                "ADD",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    // Restore stock for a specific order.
    @Transactional
    public Inventory restoreStock(
            Long orderId,
            Long productId,
            Integer quantity) {

        validateOrderId(orderId);
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        int outstanding = getOutstandingReservation(orderId, productId);

        if (outstanding < quantity) {
            throw new IllegalArgumentException(
                    "Cannot restore stock. Order reservation is insufficient"
            );
        }

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setAvailableQuantity(previousAvailable + quantity);
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity
        );

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                orderId,
                "RESTORE",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    // Legacy manual restoration.
    @Transactional
    public Inventory restoreStock(Long productId, Integer quantity) {
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        if (inventory.getReservedQuantity() < quantity) {
            throw new IllegalArgumentException(
                    "Cannot restore stock. Reserved quantity is insufficient"
            );
        }

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setAvailableQuantity(previousAvailable + quantity);
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity
        );

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                "RESTORE",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    // Fulfil only stock reserved by the specified order.
    @Transactional
    public Inventory fulfillStock(
            Long orderId,
            Long productId,
            Integer quantity) {

        validateOrderId(orderId);
        validateProductId(productId);
        validateQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        int outstanding = getOutstandingReservation(orderId, productId);

        if (outstanding == 0
                && transactionRepository
                        .existsByOrderIdAndProductIdAndTransactionType(
                                orderId, productId, "FULFILL")) {
            return inventory;
        }

        if (outstanding < quantity) {
            throw new IllegalArgumentException(
                    "Cannot fulfill order. Its reserved quantity is insufficient"
            );
        }

        if (inventory.getReservedQuantity() < quantity
                || inventory.getQuantity() < quantity) {
            throw new IllegalArgumentException(
                    "Cannot fulfill order. Inventory quantity is insufficient"
            );
        }

        int previousAvailable = inventory.getAvailableQuantity();

        inventory.setQuantity(inventory.getQuantity() - quantity);
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity
        );

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionRepository.save(new InventoryTransaction(
                productId,
                orderId,
                "FULFILL",
                quantity,
                previousAvailable,
                savedInventory.getAvailableQuantity()
        ));

        return savedInventory;
    }

    private int getOutstandingReservation(Long orderId, Long productId) {
        List<InventoryTransaction> transactions =
                transactionRepository.findByOrderIdAndProductIdOrderByCreatedAtAsc(
                        orderId, productId
                );

        int outstanding = 0;

        for (InventoryTransaction transaction : transactions) {
            String type = transaction.getTransactionType();
            int amount = transaction.getQuantity();

            if ("RESERVE".equals(type)) {
                outstanding += amount;
            } else if ("RESTORE".equals(type) || "FULFILL".equals(type)) {
                outstanding -= amount;
            }
        }

        return outstanding;
    }

    private Inventory getInventoryForUpdate(Long productId) {
        return inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for product ID: " + productId
                ));
    }

    private void validateOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException("Invalid order ID");
        }
    }

    private void validateProductId(Long productId) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Invalid product ID");
        }
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }
    }
}
