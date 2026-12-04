package com.shopsphere.inventory_service.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.shopsphere.inventory_service.audit.InventoryTransaction;
import com.shopsphere.inventory_service.audit.InventoryTransactionRepository;
import com.shopsphere.inventory_service.entity.Inventory;
import com.shopsphere.inventory_service.exception.ResourceNotFoundException;
import com.shopsphere.inventory_service.repository.InventoryRepository;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryTransactionRepository transactionRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Inventory inventory;

    @BeforeEach
    void setUp() {
        inventory = new Inventory(10L, 20, 12, 8);
        inventory.setId(1L);
    }

    // GET ALL INVENTORY

    @Test
    void getAllInventoryReturnsAllRecords() {
        List<Inventory> records = List.of(
                inventory,
                new Inventory(11L, 15, 15, 0));

        when(inventoryRepository.findAll()).thenReturn(records);

        List<Inventory> result = inventoryService.getAllInventory();

        assertEquals(2, result.size());
        assertEquals(records, result);
        verify(inventoryRepository).findAll();
    }

    @Test
    void getAllInventoryReturnsEmptyList() {
        when(inventoryRepository.findAll()).thenReturn(List.of());

        assertTrue(inventoryService.getAllInventory().isEmpty());
    }

    // GET INVENTORY BY PRODUCT ID

    @Test
    void getInventoryByProductIdReturnsInventory() {
        when(inventoryRepository.findByProductId(10L))
                .thenReturn(Optional.of(inventory));

        Inventory result = inventoryService.getInventoryByProductId(10L);

        assertSame(inventory, result);
        assertEquals(10L, result.getProductId());
    }

    @Test
    void getInventoryByProductIdThrowsWhenMissing() {
        when(inventoryRepository.findByProductId(99L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> inventoryService.getInventoryByProductId(99L));

        assertEquals(
                "Inventory not found for product ID: 99",
                exception.getMessage());
    }

    // INITIALIZE INVENTORY

    @Test
    void initializeInventorySuccessfullyAndCreatesAudit() {
        when(inventoryRepository.findByProductId(20L))
                .thenReturn(Optional.empty());

        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(transactionRepository.save(any(InventoryTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory result = inventoryService.initializeInventory(20L, 50);

        assertEquals(20L, result.getProductId());
        assertEquals(50, result.getQuantity());
        assertEquals(50, result.getAvailableQuantity());
        assertEquals(0, result.getReservedQuantity());

        ArgumentCaptor<InventoryTransaction> captor =
                ArgumentCaptor.forClass(InventoryTransaction.class);

        verify(transactionRepository).save(captor.capture());

        InventoryTransaction audit = captor.getValue();
        assertEquals(20L, audit.getProductId());
        assertEquals("INIT", audit.getTransactionType());
        assertEquals(50, audit.getQuantity());
        assertEquals(0, audit.getPreviousAvailableQuantity());
        assertEquals(50, audit.getNewAvailableQuantity());
    }

    @Test
    void initializeInventoryRejectsNullProductId() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(null, 10));

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void initializeInventoryRejectsZeroProductId() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(0L, 10));
    }

    @Test
    void initializeInventoryRejectsNegativeProductId() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(-1L, 10));
    }

    @Test
    void initializeInventoryRejectsNullQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(20L, null));
    }

    @Test
    void initializeInventoryRejectsZeroQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(20L, 0));
    }

    @Test
    void initializeInventoryRejectsNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(20L, -5));
    }

    @Test
    void initializeInventoryRejectsExistingRecord() {
        when(inventoryRepository.findByProductId(10L))
                .thenReturn(Optional.of(inventory));

        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.initializeInventory(10L, 50));

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    // REDUCE STOCK

    @Test
    void reduceStockSuccessfullyAndCreatesAudit() {
        when(inventoryRepository.findByProductIdForUpdate(10L))
                .thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(transactionRepository.save(any(InventoryTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory result = inventoryService.reduceStock(10L, 5);

        // Physical stock reduction: total and available decrease.
        // Reserved stock remains unchanged.
        assertEquals(15, result.getQuantity());
        assertEquals(7, result.getAvailableQuantity());
        assertEquals(8, result.getReservedQuantity());

        ArgumentCaptor<InventoryTransaction> captor =
                ArgumentCaptor.forClass(InventoryTransaction.class);

        verify(transactionRepository).save(captor.capture());

        InventoryTransaction audit = captor.getValue();
        assertEquals("REDUCE", audit.getTransactionType());
        assertEquals(5, audit.getQuantity());
        assertEquals(12, audit.getPreviousAvailableQuantity());
        assertEquals(7, audit.getNewAvailableQuantity());
    }

    @Test
    void reduceStockRejectsNullQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.reduceStock(10L, null));

        verify(inventoryRepository, never()).findByProductIdForUpdate(any());
    }

    @Test
    void reduceStockRejectsZeroQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.reduceStock(10L, 0));
    }

    @Test
    void reduceStockRejectsNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.reduceStock(10L, -2));
    }

    @Test
    void reduceStockRejectsInsufficientAvailableStock() {
        when(inventoryRepository.findByProductIdForUpdate(10L))
                .thenReturn(Optional.of(inventory));

        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.reduceStock(10L, 13));

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void reduceStockRejectsMissingInventory() {
        when(inventoryRepository.findByProductIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> inventoryService.reduceStock(99L, 1));

        verify(inventoryRepository, never()).save(any());
    }

    // ADD STOCK

    @Test
    void addStockSuccessfullyAndCreatesAudit() {
        when(inventoryRepository.findByProductIdForUpdate(10L))
                .thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(transactionRepository.save(any(InventoryTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory result = inventoryService.addStock(10L, 10);

        assertEquals(30, result.getQuantity());
        assertEquals(22, result.getAvailableQuantity());
        assertEquals(8, result.getReservedQuantity());

        ArgumentCaptor<InventoryTransaction> captor =
                ArgumentCaptor.forClass(InventoryTransaction.class);

        verify(transactionRepository).save(captor.capture());

        InventoryTransaction audit = captor.getValue();
        assertEquals("ADD", audit.getTransactionType());
        assertEquals(10, audit.getQuantity());
        assertEquals(12, audit.getPreviousAvailableQuantity());
        assertEquals(22, audit.getNewAvailableQuantity());
    }

    @Test
    void addStockRejectsNullQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.addStock(10L, null));

        verify(inventoryRepository, never()).findByProductIdForUpdate(any());
    }

    @Test
    void addStockRejectsZeroQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.addStock(10L, 0));
    }

    @Test
    void addStockRejectsNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.addStock(10L, -10));
    }

    @Test
    void addStockRejectsMissingInventory() {
        when(inventoryRepository.findByProductIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> inventoryService.addStock(99L, 5));

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    // RESTORE STOCK

    @Test
    void restoreStockSuccessfullyAndCreatesAudit() {
        when(inventoryRepository.findByProductIdForUpdate(10L))
                .thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(transactionRepository.save(any(InventoryTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory result = inventoryService.restoreStock(10L, 3);

        assertEquals(20, result.getQuantity());
        assertEquals(15, result.getAvailableQuantity());
        assertEquals(5, result.getReservedQuantity());

        ArgumentCaptor<InventoryTransaction> captor =
                ArgumentCaptor.forClass(InventoryTransaction.class);

        verify(transactionRepository).save(captor.capture());

        InventoryTransaction audit = captor.getValue();
        assertEquals("RESTORE", audit.getTransactionType());
        assertEquals(3, audit.getQuantity());
        assertEquals(12, audit.getPreviousAvailableQuantity());
        assertEquals(15, audit.getNewAvailableQuantity());
    }

    @Test
    void restoreStockRejectsNullQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.restoreStock(10L, null));

        verify(inventoryRepository, never()).findByProductIdForUpdate(any());
    }

    @Test
    void restoreStockRejectsZeroQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.restoreStock(10L, 0));
    }

    @Test
    void restoreStockRejectsNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.restoreStock(10L, -3));
    }

    @Test
    void restoreStockRejectsInsufficientReservedQuantity() {
        when(inventoryRepository.findByProductIdForUpdate(10L))
                .thenReturn(Optional.of(inventory));

        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.restoreStock(10L, 9));

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void restoreStockRejectsMissingInventory() {
        when(inventoryRepository.findByProductIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> inventoryService.restoreStock(99L, 1));

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }
}
