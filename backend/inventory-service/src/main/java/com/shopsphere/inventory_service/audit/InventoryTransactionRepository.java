
package com.shopsphere.inventory_service.audit;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryTransactionRepository
        extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByProductIdOrderByCreatedAtDesc(
            Long productId
    );

    List<InventoryTransaction> findByOrderIdAndProductIdOrderByCreatedAtAsc(
            Long orderId,
            Long productId
    );

    boolean existsByOrderIdAndProductIdAndTransactionType(
            Long orderId,
            Long productId,
            String transactionType
    );
}
