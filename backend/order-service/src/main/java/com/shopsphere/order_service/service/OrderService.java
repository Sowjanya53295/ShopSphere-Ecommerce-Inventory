
package com.shopsphere.order_service.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.shopsphere.order_service.client.CartClient;
import com.shopsphere.order_service.client.InventoryClient;
import com.shopsphere.order_service.client.ProductClient;
import com.shopsphere.order_service.dto.CartItemResponse;
import com.shopsphere.order_service.dto.CheckoutResult;
import com.shopsphere.order_service.dto.CreateOrderRequest;
import com.shopsphere.order_service.dto.OrderItemResponse;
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

@Service
public class OrderService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final CartClient cartClient;
    private final InventoryClient inventoryClient;
    private final ProductClient productClient;
    private final CheckoutIdempotencyService checkoutIdempotencyService;

    public OrderService(
            OrderRepository orderRepository,
            CartClient cartClient,
            InventoryClient inventoryClient,
            ProductClient productClient,
            CheckoutIdempotencyService checkoutIdempotencyService) {

        this.orderRepository = orderRepository;
        this.cartClient = cartClient;
        this.inventoryClient = inventoryClient;
        this.productClient = productClient;
        this.checkoutIdempotencyService = checkoutIdempotencyService;
    }

    // 1. Get all orders - ADMIN
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {

        List<Order> orders = orderRepository.findAll();

        return orders.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 2. Place order with idempotency protection
    @Transactional
    public CheckoutResult placeOrder(
            CreateOrderRequest request,
            String customerToken,
            String idempotencyKey) {

        if (request.getUserEmail() == null
                || request.getUserEmail().isBlank()) {

            throw new IllegalArgumentException(
                    "User email is required"
            );
        }

        if (customerToken == null || customerToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Customer authentication token is required"
            );
        }

        if (idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 100) {

            throw new IllegalArgumentException(
                    "A valid Idempotency-Key is required (maximum 100 characters)"
            );
        }

        String paymentMethod = request.getPaymentMethod() == null
                ? ""
                : request.getPaymentMethod().trim();

        // Support COD and the existing simulated online payment methods.
        if (!List.of("COD", "UPI", "CARD", "NET_BANKING")
                .contains(paymentMethod.toUpperCase(java.util.Locale.ROOT))) {

            throw new IllegalArgumentException(
                    "Unsupported payment method. Supported methods: "
                            + "COD, UPI, CARD, NET_BANKING"
            );
        }

        String userEmail = request.getUserEmail().trim();
        String key = idempotencyKey.trim();

        CheckoutRequest existingRequest =
                checkoutIdempotencyService.findRequest(userEmail, key);

        if (existingRequest != null) {

            if (existingRequest.getStatus() == CheckoutStatus.COMPLETED) {

                if (existingRequest.getOrderId() == null) {
                    throw new IllegalStateException(
                            "Completed checkout has no associated order"
                    );
                }

                Order existingOrder = orderRepository
                        .findById(existingRequest.getOrderId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Original checkout order could not be found"
                                )
                        );

                return new CheckoutResult(
                        convertToResponse(existingOrder),
                        true
                );
            }

            if (existingRequest.getStatus() == CheckoutStatus.PROCESSING) {

                throw new CheckoutInProgressException(
                        "Checkout with this Idempotency-Key is already processing"
                );
            }

            throw new CheckoutInProgressException(
                    "Previous checkout attempt failed. Use a new Idempotency-Key to try again"
            );
        }

        CheckoutRequest checkoutRequest;

        try {

            checkoutRequest =
                    checkoutIdempotencyService.createRequest(userEmail, key);

        } catch (DataIntegrityViolationException duplicateKeyException) {

            CheckoutRequest duplicateRequest =
                    checkoutIdempotencyService.findRequest(userEmail, key);

            if (duplicateRequest == null) {
                throw duplicateKeyException;
            }

            if (duplicateRequest.getStatus() == CheckoutStatus.COMPLETED) {

                if (duplicateRequest.getOrderId() == null) {
                    throw new IllegalStateException(
                            "Completed checkout has no associated order"
                    );
                }

                Order existingOrder = orderRepository
                        .findById(duplicateRequest.getOrderId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Original checkout order could not be found"
                                )
                        );

                return new CheckoutResult(
                        convertToResponse(existingOrder),
                        true
                );
            }

            if (duplicateRequest.getStatus() == CheckoutStatus.PROCESSING) {

                throw new CheckoutInProgressException(
                        "Checkout with this Idempotency-Key is already processing"
                );
            }

            throw new CheckoutInProgressException(
                    "Previous checkout attempt failed. Use a new Idempotency-Key to try again"
            );
        }

        List<CartItemResponse> deductedItems = new ArrayList<>();

        try {

            List<CartItemResponse> cartItems =
                    cartClient.getCart(userEmail, customerToken);

            if (cartItems == null || cartItems.isEmpty()) {
                throw new CartEmptyException(
                        "Cannot place order. Cart is empty"
                );
            }

            Order order = new Order();

            order.setUserEmail(userEmail);
            order.setCustomerName(request.getCustomerName().trim());
            order.setPhoneNumber(request.getPhoneNumber().trim());
            order.setAddressLine(request.getAddressLine().trim());
            order.setCity(request.getCity().trim());
            order.setState(request.getState().trim());
            order.setPostalCode(request.getPostalCode().trim());
            order.setCountry(request.getCountry().trim());

            order.setPaymentMethod(
                    paymentMethod.toUpperCase(java.util.Locale.ROOT)
            );

            order.setStatus(OrderStatus.PLACED);

            BigDecimal totalAmount = BigDecimal.ZERO;

            for (CartItemResponse cartItem : cartItems) {

                if (cartItem.getProductId() == null
                        || cartItem.getProductName() == null
                        || cartItem.getPrice() == null
                        || cartItem.getPrice().signum() <= 0
                        || cartItem.getQuantity() == null
                        || cartItem.getQuantity() <= 0) {

                    throw new IllegalStateException(
                            "Invalid product information in cart"
                    );
                }

                ProductResponse product =
                        productClient.getProduct(cartItem.getProductId());

                if (product == null
                        || product.getId() == null
                        || !product.getId().equals(cartItem.getProductId())
                        || product.getName() == null
                        || product.getPrice() == null
                        || product.getPrice().signum() <= 0) {

                    throw new IllegalStateException(
                            "Invalid product information from Product Service"
                    );
                }

                if (cartItem.getPrice().compareTo(product.getPrice()) != 0) {

                    throw new IllegalStateException(
                            "Price changed for product: "
                                    + product.getName()
                                    + ". Current price: "
                                    + product.getPrice()
                                    + ". Please refresh your cart."
                    );
                }

                OrderItem orderItem = new OrderItem();

                orderItem.setProductId(product.getId());
                orderItem.setProductName(product.getName());
                orderItem.setPrice(product.getPrice());
                orderItem.setQuantity(cartItem.getQuantity());

                BigDecimal subtotal = product.getPrice()
                        .multiply(
                                BigDecimal.valueOf(cartItem.getQuantity())
                        );

                orderItem.setSubtotal(subtotal);
                order.addItem(orderItem);

                totalAmount = totalAmount.add(subtotal);
            }

            order.setTotalAmount(totalAmount);

            try {

                // Save the order first to generate its ID.
                Order savedOrder = orderRepository.save(order);
                Long savedOrderId = savedOrder.getId();

                if (savedOrderId == null) {
                    throw new IllegalStateException(
                            "Order ID was not generated"
                    );
                }

                // Reserve inventory against this specific order.
                for (CartItemResponse cartItem : cartItems) {

                    inventoryClient.reserveStock(
                            savedOrderId,
                            cartItem.getProductId(),
                            cartItem.getQuantity()
                    );

                    deductedItems.add(cartItem);
                }

                Long checkoutRequestId = checkoutRequest.getId();

                // Run remote cleanup only after the order DB transaction commits.
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {

                                // Complete idempotency independently.
                                try {

                                    checkoutIdempotencyService.markCompleted(
                                            checkoutRequestId,
                                            savedOrderId
                                    );

                                } catch (RuntimeException completionError) {

                                    log.error(
                                            "Order {} was committed, but checkout {} "
                                                    + "could not be marked COMPLETED",
                                            savedOrderId,
                                            checkoutRequestId,
                                            completionError
                                    );
                                }

                                // Clear the cart after the order is committed.
                                try {

                                    cartClient.clearCart(
                                            userEmail,
                                            customerToken
                                    );

                                } catch (RuntimeException cartError) {

                                    log.error(
                                            "Order {} was committed, but the cart "
                                                    + "could not be cleared for customer {}. "
                                                    + "Cart cleanup is required.",
                                            savedOrderId,
                                            userEmail,
                                            cartError
                                    );
                                }
                            }
                        }
                );

                return new CheckoutResult(
                        convertToResponse(savedOrder),
                        false
                );

            } catch (RuntimeException ex) {

                // Restore only inventory reserved for this order.
                Long failedOrderId = order.getId();

                if (failedOrderId != null) {

                    for (CartItemResponse item : deductedItems) {

                        try {

                            inventoryClient.restoreStock(
                                    failedOrderId,
                                    item.getProductId(),
                                    item.getQuantity()
                            );

                        } catch (RuntimeException compensationError) {

                            ex.addSuppressed(compensationError);
                        }
                    }
                }

                throw ex;
            }

        } catch (RuntimeException ex) {

            try {

                checkoutIdempotencyService.markFailed(
                        checkoutRequest.getId()
                );

            } catch (RuntimeException statusError) {

                ex.addSuppressed(statusError);
            }

            throw ex;
        }
    }

    // 3. Get order by ID
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        return convertToResponse(order);
    }

    // 4. Get a customer's order by ID - OWNER ONLY
    @Transactional(readOnly = true)
    public OrderResponse getOrderByIdForUser(
            Long orderId,
            String userEmail) {

        if (userEmail == null || userEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "User email is required"
            );
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        if (!order.getUserEmail()
                .equalsIgnoreCase(userEmail.trim())) {

            throw new AccessDeniedException(
                    "You are not allowed to view this order"
            );
        }

        return convertToResponse(order);
    }

    // 5. Get orders by customer email
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUser(String userEmail) {

        if (userEmail == null || userEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "User email is required"
            );
        }

        List<Order> orders =
                orderRepository.findByUserEmailOrderByCreatedAtDesc(
                        userEmail.trim()
                );

        return orders.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 6. Cancel order - OWNER ONLY
    // Only PLACED orders can be cancelled.
    @Transactional
    public OrderResponse cancelOrder(
            Long orderId,
            String userEmail) {

        if (userEmail == null || userEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "User email is required"
            );
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        if (!order.getUserEmail()
                .equalsIgnoreCase(userEmail.trim())) {

            throw new AccessDeniedException(
                    "You are not authorized to cancel this order"
            );
        }

        if (order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalStateException(
                    "Only PLACED orders can be cancelled. Current status: "
                            + order.getStatus()
            );
        }

        List<OrderItem> restoredItems = new ArrayList<>();

        try {

            for (OrderItem item : order.getItems()) {

                inventoryClient.restoreStock(
                        order.getId(),
                        item.getProductId(),
                        item.getQuantity()
                );

                restoredItems.add(item);
            }

            order.setStatus(OrderStatus.CANCELLED);

            Order cancelledOrder = orderRepository.save(order);

            return convertToResponse(cancelledOrder);

        } catch (RuntimeException ex) {

            Collections.reverse(restoredItems);

            for (OrderItem item : restoredItems) {

                try {

                    inventoryClient.reserveStock(
                            order.getId(),
                            item.getProductId(),
                            item.getQuantity()
                    );

                } catch (RuntimeException compensationError) {

                    ex.addSuppressed(compensationError);
                }
            }

            throw ex;
        }
    }

    // 7. Customer status updates are disabled
    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus status,
            String userEmail) {

        throw new AccessDeniedException(
                "Order status updates are reserved for administrators"
        );
    }

    // 8. Admin updates order status
    // Inventory is fulfilled when an order moves from PROCESSING to SHIPPED.
    @Transactional
    public OrderResponse updateOrderStatusByAdmin(
            Long orderId,
            OrderStatus newStatus) {

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "New order status is required"
            );
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        OrderStatus currentStatus = order.getStatus();

        boolean validTransition =
                (currentStatus == OrderStatus.PLACED
                        && newStatus == OrderStatus.CONFIRMED)
                || (currentStatus == OrderStatus.CONFIRMED
                        && newStatus == OrderStatus.PROCESSING)
                || (currentStatus == OrderStatus.PROCESSING
                        && newStatus == OrderStatus.SHIPPED)
                || (currentStatus == OrderStatus.SHIPPED
                        && newStatus == OrderStatus.DELIVERED);

        if (!validTransition) {
            throw new IllegalStateException(
                    "Invalid order status transition: "
                            + currentStatus + " -> " + newStatus
            );
        }

        // Fulfil reserved inventory before marking the order as shipped.
        if (currentStatus == OrderStatus.PROCESSING
                && newStatus == OrderStatus.SHIPPED) {

            Map<Long, Integer> productQuantities = new LinkedHashMap<>();

            for (OrderItem item : order.getItems()) {

                productQuantities.merge(
                        item.getProductId(),
                        item.getQuantity(),
                        Integer::sum
                );
            }

            for (Map.Entry<Long, Integer> entry
                    : productQuantities.entrySet()) {

                inventoryClient.fulfillStock(
                        order.getId(),
                        entry.getKey(),
                        entry.getValue()
                );
            }
        }

        order.setStatus(newStatus);

        Order updatedOrder = orderRepository.save(order);

        return convertToResponse(updatedOrder);
    }

    // 9. Confirm order payment - PAYMENT SERVICE ONLY
    // Idempotent for an already-confirmed order.
    @Transactional
    public OrderResponse confirmOrderPayment(
            Long orderId,
            String paymentMethod) {

        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException(
                    "Payment method is required"
            );
        }

        String method = paymentMethod.trim().toUpperCase();

        if (!List.of("UPI", "CARD", "NET_BANKING").contains(method)) {
            throw new IllegalArgumentException(
                    "Invalid online payment method: " + method
            );
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        if (order.getStatus() == OrderStatus.CONFIRMED) {

            if (!method.equalsIgnoreCase(order.getPaymentMethod())) {
                throw new IllegalStateException(
                        "Order is already confirmed with payment method: "
                                + order.getPaymentMethod()
                );
            }

            return convertToResponse(order);
        }

        if (order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalStateException(
                    "Payment cannot be confirmed for an order with status: "
                            + order.getStatus()
            );
        }

        order.setPaymentMethod(method);
        order.setStatus(OrderStatus.CONFIRMED);

        Order updatedOrder = orderRepository.save(order);

        return convertToResponse(updatedOrder);
    }

    // 10. Convert Order entity into OrderResponse DTO
    private OrderResponse convertToResponse(Order order) {

        List<OrderItemResponse> itemResponses =
                order.getItems().stream()
                        .map(item -> new OrderItemResponse(
                                item.getId(),
                                item.getProductId(),
                                item.getProductName(),
                                item.getPrice(),
                                item.getQuantity(),
                                item.getSubtotal()
                        ))
                        .toList();

        return new OrderResponse(
                order.getId(),
                order.getUserEmail(),
                order.getCustomerName(),
                order.getPhoneNumber(),
                order.getAddressLine(),
                order.getCity(),
                order.getState(),
                order.getPostalCode(),
                order.getCountry(),
                order.getPaymentMethod(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt(),
                itemResponses
        );
    }
}
