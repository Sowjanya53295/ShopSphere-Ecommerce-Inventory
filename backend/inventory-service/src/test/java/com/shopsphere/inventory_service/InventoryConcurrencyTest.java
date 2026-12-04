
package com.shopsphere.inventory_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.shopsphere.inventory_service.entity.Inventory;
import com.shopsphere.inventory_service.repository.InventoryRepository;

import jakarta.persistence.OptimisticLockException;

@SpringBootTest
@ActiveProfiles("test")
class InventoryConcurrencyTest {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldDetectConcurrentUpdate() throws Exception {

        // Generate a unique temporary product ID.
        // Never use an actual catalogue product.
        Long productId = generateUniqueProductId();

        Inventory testInventory = inventoryRepository.saveAndFlush(
                new Inventory(productId, 10, 10, 0)
        );

        CountDownLatch loadedLatch = new CountDownLatch(2);
        CountDownLatch updateLatch = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<Boolean> first = executor.submit(
                    () -> attemptUpdate(productId, loadedLatch, updateLatch)
            );

            Future<Boolean> second = executor.submit(
                    () -> attemptUpdate(productId, loadedLatch, updateLatch)
            );

            boolean bothLoaded =
                    loadedLatch.await(15, TimeUnit.SECONDS);

            // Release both transactions to update the same version.
            updateLatch.countDown();

            assertTrue(
                    bothLoaded,
                    "Both transactions should load the same inventory record"
            );

            boolean firstSucceeded = first.get(15, TimeUnit.SECONDS);
            boolean secondSucceeded = second.get(15, TimeUnit.SECONDS);

            int successCount =
                    (firstSucceeded ? 1 : 0)
                    + (secondSucceeded ? 1 : 0);

            int conflictCount = 2 - successCount;

            assertEquals(
                    1,
                    successCount,
                    "Exactly one transaction should succeed"
            );

            assertEquals(
                    1,
                    conflictCount,
                    "Exactly one transaction should fail due to optimistic locking"
            );

            Inventory updatedInventory =
                    inventoryRepository.findByProductId(productId)
                            .orElseThrow();

            assertEquals(11, updatedInventory.getQuantity());
            assertEquals(11, updatedInventory.getAvailableQuantity());
            assertEquals(0, updatedInventory.getReservedQuantity());

            System.out.println(
                    "Optimistic locking test passed!"
            );

        } finally {

            // Release any waiting transaction.
            updateLatch.countDown();

            executor.shutdownNow();

            if (!executor.awaitTermination(15, TimeUnit.SECONDS)) {
                throw new AssertionError(
                        "Concurrency test threads did not terminate"
                );
            }

            // Delete only the temporary test inventory.
            inventoryRepository.deleteById(testInventory.getId());
            inventoryRepository.flush();
        }
    }

    private Long generateUniqueProductId() {

        Long productId;

        do {
            productId =
                    UUID.randomUUID().getMostSignificantBits()
                            & Long.MAX_VALUE;

        } while (productId == 0
                || inventoryRepository.findByProductId(productId).isPresent());

        return productId;
    }

    private boolean attemptUpdate(
            Long productId,
            CountDownLatch loadedLatch,
            CountDownLatch updateLatch) {

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        try {

            transaction.executeWithoutResult(status -> {

                Inventory inventory =
                        inventoryRepository.findByProductId(productId)
                                .orElseThrow();

                loadedLatch.countDown();

                try {

                    if (!loadedLatch.await(15, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Both transactions did not load inventory"
                        );
                    }

                    if (!updateLatch.await(15, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Concurrent update was not released"
                        );
                    }

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(
                            "Concurrency test interrupted", e
                    );
                }

                // Maintain the stock-balance invariant.
                inventory.setQuantity(
                        inventory.getQuantity() + 1
                );

                inventory.setAvailableQuantity(
                        inventory.getAvailableQuantity() + 1
                );
            });

            return true;

        } catch (RuntimeException e) {

            if (isOptimisticLockConflict(e)) {
                return false;
            }

            throw e;
        }
    }

    private boolean isOptimisticLockConflict(Throwable error) {

        while (error != null) {

            if (error instanceof OptimisticLockingFailureException
                    || error instanceof OptimisticLockException
                    || error.getClass().getSimpleName()
                            .contains("StaleObjectState")) {

                return true;
            }

            error = error.getCause();
        }

        return false;
    }
}
