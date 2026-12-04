
package com.shopsphere.order_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.shopsphere.order_service.dto.CheckoutResult;
import com.shopsphere.order_service.dto.CreateOrderRequest;
import com.shopsphere.order_service.dto.OrderResponse;
import com.shopsphere.order_service.entity.OrderStatus;
import com.shopsphere.order_service.service.OrderService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // 1. Get all orders - ADMIN ONLY
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    // 2. Place order - AUTHENTICATED CUSTOMER
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {

        request.setUserEmail(jwt.getSubject());

        CheckoutResult result = orderService.placeOrder(
                request,
                jwt.getTokenValue(),
                idempotencyKey
        );

        HttpStatus status = result.replayed()
                ? HttpStatus.OK
                : HttpStatus.CREATED;

        return ResponseEntity
                .status(status)
                .body(result.order());
    }

    // 3. Get order by ID - OWNER OR ADMIN
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable Long orderId,
            Authentication authentication) {

        OrderResponse order = orderService.getOrderById(orderId);

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin &&
                !order.getUserEmail().equalsIgnoreCase(authentication.getName())) {

            throw new AccessDeniedException(
                    "You are not allowed to view this order"
            );
        }

        return ResponseEntity.ok(order);
    }

    // 4. Get logged-in customer's orders
    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            Authentication authentication) {

        return ResponseEntity.ok(
                orderService.getOrdersByUser(authentication.getName())
        );
    }

    // 5. Cancel order - OWNER ONLY
    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable Long orderId,
            Authentication authentication) {

        return ResponseEntity.ok(
                orderService.cancelOrder(orderId, authentication.getName())
        );
    }

    // 6. Update order status - ADMIN ONLY
    @PutMapping("/{orderId}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam OrderStatus status) {

        return ResponseEntity.ok(
                orderService.updateOrderStatusByAdmin(orderId, status)
        );
    }

    // 7. Confirm order payment - PAYMENT SERVICE ONLY
    @PutMapping("/{orderId}/payment-confirmation")
    public ResponseEntity<OrderResponse> confirmOrderPayment(
            @PathVariable Long orderId,
            @RequestParam String paymentMethod) {


        return ResponseEntity.ok(
                orderService.confirmOrderPayment(
                        orderId,
                        paymentMethod
                )
        );
    }
}
