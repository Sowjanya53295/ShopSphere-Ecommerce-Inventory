
package com.shopsphere.order_service.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.shopsphere.order_service.client.CartClient;
import com.shopsphere.order_service.client.InventoryClient;
import com.shopsphere.order_service.client.ProductClient;
import com.shopsphere.order_service.dto.CartItemResponse;
import com.shopsphere.order_service.dto.CheckoutResult;
import com.shopsphere.order_service.dto.CreateOrderRequest;
import com.shopsphere.order_service.dto.OrderResponse;
import com.shopsphere.order_service.dto.ProductResponse;
import com.shopsphere.order_service.entity.CheckoutRequest;
import com.shopsphere.order_service.entity.CheckoutRequest.CheckoutStatus;
import com.shopsphere.order_service.entity.Order;
import com.shopsphere.order_service.entity.OrderItem;
import com.shopsphere.order_service.entity.OrderStatus;
import com.shopsphere.order_service.exception.CartEmptyException;
import com.shopsphere.order_service.exception.CheckoutInProgressException;
import com.shopsphere.order_service.exception.ResourceNotFoundException;
import com.shopsphere.order_service.repository.OrderRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartClient cartClient;

    @Mock
    private InventoryClient inventoryClient;

    @Mock
    private ProductClient productClient;

    @Mock
    private CheckoutIdempotencyService checkoutIdempotencyService;

    @InjectMocks
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        // No Spring context or database is started.
    }

    @AfterEach
    void cleanTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private Order createOrder(Long id, OrderStatus status) {
        Order order = new Order();
        order.setId(id);
        order.setUserEmail("customer@example.com");
        order.setCustomerName("Test Customer");
        order.setPhoneNumber("9876543210");
        order.setAddressLine("Test Street");
        order.setCity("Hyderabad");
        order.setState("Telangana");
        order.setPostalCode("500001");
        order.setCountry("India");
        order.setPaymentMethod("COD");
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setStatus(status);
        return order;
    }

    private CreateOrderRequest createRequest() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setUserEmail("customer@example.com");
        request.setCustomerName("Test Customer");
        request.setPhoneNumber("9876543210");
        request.setAddressLine("Test Street");
        request.setCity("Hyderabad");
        request.setState("Telangana");
        request.setPostalCode("500001");
        request.setCountry("India");
        request.setPaymentMethod("COD");
        return request;
    }

    private CartItemResponse createCartItem() {
        CartItemResponse item = new CartItemResponse();
        item.setProductId(1L);
        item.setProductName("Test Product");
        item.setPrice(new BigDecimal("50.00"));
        item.setQuantity(2);
        return item;
    }

    private ProductResponse createProduct() {
        ProductResponse product = new ProductResponse();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(new BigDecimal("50.00"));
        product.setQuantity(10);
        return product;
    }

    private OrderItem createOrderItem(Long productId, int quantity) {
        OrderItem item = new OrderItem();
        item.setProductId(productId);
        item.setProductName("Test Product");
        item.setPrice(new BigDecimal("50.00"));
        item.setQuantity(quantity);
        item.setSubtotal(new BigDecimal("50.00").multiply(
                BigDecimal.valueOf(quantity)));
        return item;
    }

    // --------------------------------------------------
    // GET ALL ORDERS
    // --------------------------------------------------

    @Test
    void getAllOrdersReturnsOrders() {
        when(orderRepository.findAll()).thenReturn(
                List.of(createOrder(1L, OrderStatus.PLACED)));

        List<OrderResponse> result = orderService.getAllOrders();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
        verify(orderRepository).findAll();
    }

    @Test
    void getAllOrdersReturnsEmptyList() {
        when(orderRepository.findAll()).thenReturn(List.of());

        List<OrderResponse> result = orderService.getAllOrders();

        assertTrue(result.isEmpty());
    }

    // --------------------------------------------------
    // GET ORDER BY ID
    // --------------------------------------------------

    @Test
    void getOrderByIdReturnsOrder() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(createOrder(1L, OrderStatus.PLACED)));

        OrderResponse result = orderService.getOrderById(1L);

        assertEquals(1L, result.getId());
        assertEquals(OrderStatus.PLACED, result.getStatus());
    }

    @Test
    void getOrderByIdThrowsWhenMissing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getOrderById(99L)
        );
    }

    // --------------------------------------------------
    // CUSTOMER ORDER ACCESS
    // --------------------------------------------------

    @Test
    void getOrderByIdForUserAllowsOwner() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(createOrder(1L, OrderStatus.PLACED)));

        OrderResponse result = orderService.getOrderByIdForUser(
                1L, " CUSTOMER@example.com ");

        assertEquals(1L, result.getId());
    }

    @Test
    void getOrderByIdForUserRejectsDifferentUser() {
        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(createOrder(1L, OrderStatus.PLACED)));

        assertThrows(
                AccessDeniedException.class,
                () -> orderService.getOrderByIdForUser(
                        1L, "other@example.com")
        );
    }

    @Test
    void getOrderByIdForUserRejectsBlankEmail() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.getOrderByIdForUser(1L, " ")
        );

        verifyNoInteractions(orderRepository);
    }

    @Test
    void getOrdersByUserReturnsCustomerOrders() {
        when(orderRepository.findByUserEmailOrderByCreatedAtDesc(
                "customer@example.com"))
                .thenReturn(List.of(
                        createOrder(1L, OrderStatus.PLACED),
                        createOrder(2L, OrderStatus.DELIVERED)));

        List<OrderResponse> result =
                orderService.getOrdersByUser(" customer@example.com ");

        assertEquals(2, result.size());
        verify(orderRepository)
                .findByUserEmailOrderByCreatedAtDesc(
                        "customer@example.com");
    }

    @Test
    void getOrdersByUserRejectsBlankEmail() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.getOrdersByUser(" ")
        );

        verifyNoInteractions(orderRepository);
    }

    // --------------------------------------------------
    // CHECKOUT VALIDATION
    // --------------------------------------------------

    @Test
    void placeOrderRejectsMissingEmail() {
        CreateOrderRequest request = createRequest();
        request.setUserEmail(" ");

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(request, "token", "key")
        );

        verifyNoInteractions(checkoutIdempotencyService);
    }

    @Test
    void placeOrderRejectsMissingToken() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(createRequest(), " ", "key")
        );

        verifyNoInteractions(checkoutIdempotencyService);
    }

    @Test
    void placeOrderRejectsMissingIdempotencyKey() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(createRequest(), "token", " ")
        );

        verifyNoInteractions(checkoutIdempotencyService);
    }

    @Test
    void placeOrderRejectsLongIdempotencyKey() {
        String key = "a".repeat(101);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        createRequest(), "token", key)
        );

        verifyNoInteractions(checkoutIdempotencyService);
    }

    @Test
    void placeOrderAllowsOnlinePaymentMethodToProceed() {
        CreateOrderRequest request = createRequest();
        request.setPaymentMethod("UPI");

        CheckoutRequest checkout = mock(CheckoutRequest.class);
        when(checkout.getId()).thenReturn(12L);

        when(checkoutIdempotencyService.findRequest(
                "customer@example.com", "key"))
                .thenReturn(null);

        when(checkoutIdempotencyService.createRequest(
                "customer@example.com", "key"))
                .thenReturn(checkout);

        when(cartClient.getCart("customer@example.com", "token"))
                .thenReturn(List.of());

        assertThrows(
                CartEmptyException.class,
                () -> orderService.placeOrder(request, "token", "key")
        );

        verify(checkoutIdempotencyService).markFailed(12L);
        verifyNoInteractions(inventoryClient);
    }

    // --------------------------------------------------
    // CHECKOUT FAILURE PATHS
    // --------------------------------------------------

    @Test
    void placeOrderRejectsEmptyCartAndMarksCheckoutFailed() {
        CheckoutRequest checkout = mock(CheckoutRequest.class);
        when(checkout.getId()).thenReturn(10L);

        when(checkoutIdempotencyService.createRequest(
                "customer@example.com", "key"))
                .thenReturn(checkout);

        when(cartClient.getCart("customer@example.com", "token"))
                .thenReturn(List.of());

        assertThrows(
                CartEmptyException.class,
                () -> orderService.placeOrder(
                        createRequest(), "token", "key")
        );

        verify(checkoutIdempotencyService).markFailed(10L);
        verifyNoInteractions(inventoryClient);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrderRejectsInvalidCartItem() {
        CheckoutRequest checkout = mock(CheckoutRequest.class);
        when(checkout.getId()).thenReturn(11L);

        CartItemResponse invalidItem = createCartItem();
        invalidItem.setQuantity(0);

        when(checkoutIdempotencyService.createRequest(anyString(), anyString()))
                .thenReturn(checkout);
        when(cartClient.getCart(anyString(), anyString()))
                .thenReturn(List.of(invalidItem));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.placeOrder(
                        createRequest(), "token", "key")
        );

        verify(checkoutIdempotencyService).markFailed(11L);
        verifyNoInteractions(productClient, inventoryClient);
    }

    @Test
    void placeOrderRejectsChangedProductPrice() {
        CheckoutRequest checkout = mock(CheckoutRequest.class);
        when(checkout.getId()).thenReturn(12L);

        ProductResponse product = createProduct();
        product.setPrice(new BigDecimal("60.00"));

        when(checkoutIdempotencyService.createRequest(anyString(), anyString()))
                .thenReturn(checkout);
        when(cartClient.getCart(anyString(), anyString()))
                .thenReturn(List.of(createCartItem()));
        when(productClient.getProduct(1L)).thenReturn(product);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.placeOrder(
                        createRequest(), "token", "key")
        );

        verify(checkoutIdempotencyService).markFailed(12L);
        verifyNoInteractions(inventoryClient);
        verify(orderRepository, never()).save(any(Order.class));
    }

    // --------------------------------------------------
    // CHECKOUT IDEMPOTENCY
    // --------------------------------------------------

    @Test
    void placeOrderReturnsExistingCompletedCheckout() {
        CheckoutRequest existing = mock(CheckoutRequest.class);

        when(existing.getStatus()).thenReturn(CheckoutStatus.COMPLETED);
        when(existing.getOrderId()).thenReturn(25L);

        when(checkoutIdempotencyService.findRequest(
                "customer@example.com", "key"))
                .thenReturn(existing);

        when(orderRepository.findById(25L))
                .thenReturn(Optional.of(
                        createOrder(25L, OrderStatus.PLACED)));

        CheckoutResult result = orderService.placeOrder(
                createRequest(), "token", "key");

        assertTrue(result.replayed());
        assertEquals(25L, result.order().getId());

        verifyNoInteractions(cartClient, inventoryClient, productClient);
    }

    @Test
    void placeOrderRejectsCheckoutAlreadyProcessing() {
        CheckoutRequest existing = mock(CheckoutRequest.class);
        when(existing.getStatus()).thenReturn(CheckoutStatus.PROCESSING);

        when(checkoutIdempotencyService.findRequest(anyString(), anyString()))
                .thenReturn(existing);

        assertThrows(
                CheckoutInProgressException.class,
                () -> orderService.placeOrder(
                        createRequest(), "token", "key")
        );

        verifyNoInteractions(cartClient, inventoryClient);
    }

    @Test
    void placeOrderRejectsPreviouslyFailedCheckout() {
        CheckoutRequest existing = mock(CheckoutRequest.class);
        when(existing.getStatus()).thenReturn(CheckoutStatus.FAILED);

        when(checkoutIdempotencyService.findRequest(anyString(), anyString()))
                .thenReturn(existing);

        assertThrows(
                CheckoutInProgressException.class,
                () -> orderService.placeOrder(
                        createRequest(), "token", "key")
        );

        verifyNoInteractions(cartClient, inventoryClient);
    }

    // --------------------------------------------------
    // SUCCESSFUL CHECKOUT
    // --------------------------------------------------

    @Test
    void placeOrderCreatesOrderAndRegistersCompletionCallback() {
        TransactionSynchronizationManager.initSynchronization();

        CheckoutRequest checkout = mock(CheckoutRequest.class);
        when(checkout.getId()).thenReturn(20L);

        when(checkoutIdempotencyService.createRequest(anyString(), anyString()))
                .thenReturn(checkout);

        when(cartClient.getCart(anyString(), anyString()))
                .thenReturn(List.of(createCartItem()));

        when(productClient.getProduct(1L)).thenReturn(createProduct());

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(50L);
            return saved;
        });

        CheckoutResult result = orderService.placeOrder(
                createRequest(), "token", "key");

        assertFalse(result.replayed());
        assertEquals(50L, result.order().getId());
        assertEquals(new BigDecimal("100.00"), result.order().getTotalAmount());
        assertEquals(OrderStatus.PLACED, result.order().getStatus());
        assertEquals(1, result.order().getItems().size());

        verify(inventoryClient).reserveStock(50L, 1L, 2);
        verify(orderRepository).save(any(Order.class));
        verify(cartClient, never()).clearCart("customer@example.com", "token");
        verify(checkoutIdempotencyService, never())
                .markFailed(anyLong());

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronization -> synchronization.afterCommit());

        verify(cartClient).clearCart("customer@example.com", "token");

        verify(checkoutIdempotencyService).markCompleted(20L, 50L);
    }

    // --------------------------------------------------
    // ORDER CANCELLATION
    // --------------------------------------------------

    @Test
    void cancelOrderRejectsBlankEmail() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.cancelOrder(1L, " ")
        );

        verifyNoInteractions(orderRepository, inventoryClient);
    }

    @Test
    void cancelOrderRejectsMissingOrder() {
        when(orderRepository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.cancelOrder(99L, "customer@example.com")
        );
    }

    @Test
    void cancelOrderRejectsDifferentOwner() {
        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(
                        createOrder(1L, OrderStatus.PLACED)));

        assertThrows(
                AccessDeniedException.class,
                () -> orderService.cancelOrder(1L, "other@example.com")
        );

        verifyNoInteractions(inventoryClient);
    }

    @Test
    void cancelOrderRejectsNonPlacedOrder() {
        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(
                        createOrder(1L, OrderStatus.SHIPPED)));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.cancelOrder(1L, "customer@example.com")
        );

        verifyNoInteractions(inventoryClient);
    }

    @Test
    void cancelOrderRestoresInventoryAndChangesStatus() {
        Order order = createOrder(1L, OrderStatus.PLACED);
        order.addItem(createOrderItem(1L, 2));

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result =
                orderService.cancelOrder(1L, "customer@example.com");

        assertEquals(OrderStatus.CANCELLED, result.getStatus());

        verify(inventoryClient).restoreStock(1L, 1L, 2);
        verify(orderRepository).save(order);
    }

    @Test
    void cancelOrderCompensatesWhenLaterInventoryRestoreFails() {
        Order order = createOrder(1L, OrderStatus.PLACED);
        order.addItem(createOrderItem(1L, 2));
        order.addItem(createOrderItem(2L, 1));

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));

        when(inventoryClient.restoreStock(1L, 1L, 2))
                .thenReturn(mock(
                        com.shopsphere.order_service.dto.InventoryResponse.class));

        doThrow(new RuntimeException("Inventory unavailable"))
                .when(inventoryClient).restoreStock(1L, 2L, 1);

        assertThrows(
                RuntimeException.class,
                () -> orderService.cancelOrder(1L, "customer@example.com")
        );

        verify(inventoryClient).reserveStock(1L, 1L, 2);
        verify(orderRepository, never()).save(any(Order.class));
    }

    // --------------------------------------------------
    // CUSTOMER STATUS UPDATE
    // --------------------------------------------------

    @Test
    void customerCannotUpdateOrderStatus() {
        assertThrows(
                AccessDeniedException.class,
                () -> orderService.updateOrderStatus(
                        1L, OrderStatus.SHIPPED, "customer@example.com")
        );

        verifyNoInteractions(orderRepository);
    }

    // --------------------------------------------------
    // ADMIN STATUS TRANSITIONS
    // --------------------------------------------------

    @Test
    void adminCanConfirmPlacedOrder() {
        Order order = createOrder(1L, OrderStatus.PLACED);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result =
                orderService.updateOrderStatusByAdmin(
                        1L, OrderStatus.CONFIRMED);

        assertEquals(OrderStatus.CONFIRMED, result.getStatus());
    }

    @Test
    void adminCanAdvanceConfirmedOrderToProcessing() {
        Order order = createOrder(1L, OrderStatus.CONFIRMED);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result =
                orderService.updateOrderStatusByAdmin(
                        1L, OrderStatus.PROCESSING);

        assertEquals(OrderStatus.PROCESSING, result.getStatus());
    }

    @Test
    void adminCanAdvanceProcessingOrderToShipped() {
        Order order = createOrder(1L, OrderStatus.PROCESSING);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result =
                orderService.updateOrderStatusByAdmin(
                        1L, OrderStatus.SHIPPED);

        assertEquals(OrderStatus.SHIPPED, result.getStatus());
    }

    @Test
    void adminCanAdvanceShippedOrderToDelivered() {
        Order order = createOrder(1L, OrderStatus.SHIPPED);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result =
                orderService.updateOrderStatusByAdmin(
                        1L, OrderStatus.DELIVERED);

        assertEquals(OrderStatus.DELIVERED, result.getStatus());
    }

    @Test
    void adminCannotSkipOrderStatus() {
        Order order = createOrder(1L, OrderStatus.PLACED);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatusByAdmin(
                        1L, OrderStatus.SHIPPED)
        );

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void adminCannotSetNullStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.updateOrderStatusByAdmin(1L, null)
        );

        verifyNoInteractions(orderRepository);
    }

    // --------------------------------------------------
    // PAYMENT CONFIRMATION
    // --------------------------------------------------

    @Test
    void confirmOrderPaymentRejectsBlankPaymentMethod() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.confirmOrderPayment(1L, " ")
        );

        verifyNoInteractions(orderRepository);
    }

    @Test
    void confirmOrderPaymentRejectsCOD() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.confirmOrderPayment(1L, "COD")
        );

        verifyNoInteractions(orderRepository);
    }

    @Test
    void confirmOrderPaymentConfirmsPlacedOrder() {
        Order order = createOrder(1L, OrderStatus.PLACED);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result =
                orderService.confirmOrderPayment(1L, "upi");

        assertEquals(OrderStatus.CONFIRMED, result.getStatus());
        assertEquals("UPI", result.getPaymentMethod());
    }

    @Test
    void confirmOrderPaymentIsIdempotentForSameMethod() {
        Order order = createOrder(1L, OrderStatus.CONFIRMED);
        order.setPaymentMethod("UPI");

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));

        OrderResponse result =
                orderService.confirmOrderPayment(1L, "UPI");

        assertEquals(OrderStatus.CONFIRMED, result.getStatus());

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void confirmOrderPaymentRejectsDifferentMethodForConfirmedOrder() {
        Order order = createOrder(1L, OrderStatus.CONFIRMED);
        order.setPaymentMethod("UPI");

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.confirmOrderPayment(1L, "CARD")
        );

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void confirmOrderPaymentRejectsCancelledOrder() {
        Order order = createOrder(1L, OrderStatus.CANCELLED);

        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.confirmOrderPayment(1L, "UPI")
        );

        verify(orderRepository, never()).save(any(Order.class));
    }
}
