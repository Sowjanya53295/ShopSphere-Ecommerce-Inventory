
package com.shopsphere.inventory_service.audit;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/transactions")
public class InventoryTransactionController {

    private final InventoryTransactionRepository transactionRepository;

    public InventoryTransactionController(
            InventoryTransactionRepository transactionRepository) {

        this.transactionRepository = transactionRepository;
    }

    @GetMapping("/product/{productId}")
    public List<InventoryTransaction> getTransactionsByProductId(
            @PathVariable Long productId) {

        return transactionRepository
                .findByProductIdOrderByCreatedAtDesc(productId);
    }
}
