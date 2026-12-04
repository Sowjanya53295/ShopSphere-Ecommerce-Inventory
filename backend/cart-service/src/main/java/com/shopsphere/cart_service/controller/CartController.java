
package com.shopsphere.cart_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.shopsphere.cart_service.dto.AddCartRequest;
import com.shopsphere.cart_service.dto.CartResponse;
import com.shopsphere.cart_service.dto.UpdateCartRequest;
import com.shopsphere.cart_service.service.CartService;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addToCart(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AddCartRequest request) {

        request.setUserEmail(jwt.getSubject());

        CartResponse response = cartService.addToCart(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<CartResponse>> getCart(
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                cartService.getCart(jwt.getSubject()));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateCartItem(
            @PathVariable Long itemId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateCartRequest request) {

        return ResponseEntity.ok(
                cartService.updateCartItem(
                        itemId, jwt.getSubject(), request));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<String> removeCartItem(
            @PathVariable Long itemId,
            @AuthenticationPrincipal Jwt jwt) {

        cartService.removeCartItem(itemId, jwt.getSubject());

        return ResponseEntity.ok(
                "Cart item removed successfully");
    }

    @DeleteMapping
    public ResponseEntity<String> clearCart(
            @AuthenticationPrincipal Jwt jwt) {

        cartService.clearCart(jwt.getSubject());

        return ResponseEntity.ok(
                "Cart cleared successfully");
    }
}
