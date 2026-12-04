
package com.shopsphere.inventory_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopsphere.inventory_service.dto.StockUpdateRequest;
import com.shopsphere.inventory_service.entity.Inventory;
import com.shopsphere.inventory_service.service.InventoryService;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public ResponseEntity<List<Inventory>> getAllInventory() {
        return ResponseEntity.ok(inventoryService.getAllInventory());
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<Inventory> getInventoryByProductId(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                inventoryService.getInventoryByProductId(productId)
        );
    }

    @GetMapping("/product/{productId}/stock")
    public ResponseEntity<Integer> getAvailableStock(
            @PathVariable Long productId) {

        Inventory inventory =
                inventoryService.getInventoryByProductId(productId);

        return ResponseEntity.ok(inventory.getAvailableQuantity());
    }

    @GetMapping("/product/{productId}/check")
    public ResponseEntity<Boolean> checkStock(
            @PathVariable Long productId,
            @RequestParam Integer quantity) {

        if (quantity == null || quantity <= 0) {
            return ResponseEntity.badRequest().body(false);
        }

        Inventory inventory =
                inventoryService.getInventoryByProductId(productId);

        return ResponseEntity.ok(
                inventory.getAvailableQuantity() >= quantity
        );
    }

    @PostMapping("/product/{productId}/initialize")
    public ResponseEntity<Inventory> initializeInventory(
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) {

        Inventory inventory = inventoryService.initializeInventory(
                productId,
                request.getQuantity()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(inventory);
    }

    // Reserve stock for a specific order
    @PutMapping("/stock/reserve/{orderId}/{productId}")
    public ResponseEntity<Inventory> reserveStock(
            @PathVariable Long orderId,
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) {

        Inventory inventory = inventoryService.reserveStock(
                orderId,
                productId,
                request.getQuantity()
        );

        return ResponseEntity.ok(inventory);
    }

    @PutMapping("/stock/reduce/{productId}")
    public ResponseEntity<Inventory> reduceStock(
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) {

        Inventory inventory = inventoryService.reduceStock(
                productId,
                request.getQuantity()
        );

        return ResponseEntity.ok(inventory);
    }

    @PutMapping("/stock/add/{productId}")
    public ResponseEntity<Inventory> addStock(
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) {

        Inventory inventory = inventoryService.addStock(
                productId,
                request.getQuantity()
        );

        return ResponseEntity.ok(inventory);
    }

    // Restore stock for a specific order
    @PutMapping("/stock/restore/{orderId}/{productId}")
    public ResponseEntity<Inventory> restoreStock(
            @PathVariable Long orderId,
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) {

        Inventory inventory = inventoryService.restoreStock(
                orderId,
                productId,
                request.getQuantity()
        );

        return ResponseEntity.ok(inventory);
    }

    // Fulfil reserved stock when an order is shipped
    @PutMapping("/stock/fulfill/{orderId}/{productId}")
    public ResponseEntity<Inventory> fulfillStock(
            @PathVariable Long orderId,
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) {

        Inventory inventory = inventoryService.fulfillStock(
                orderId,
                productId,
                request.getQuantity()
        );

        return ResponseEntity.ok(inventory);
    }
}
