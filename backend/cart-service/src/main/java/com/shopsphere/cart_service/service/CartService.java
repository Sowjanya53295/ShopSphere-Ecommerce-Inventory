
package com.shopsphere.cart_service.service;

import java.math.BigDecimal;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.shopsphere.cart_service.client.ProductClient;
import com.shopsphere.cart_service.client.InventoryClient;

import com.shopsphere.cart_service.dto.ProductResponse;
import com.shopsphere.cart_service.dto.InventoryResponse;
import com.shopsphere.cart_service.dto.AddCartRequest;
import com.shopsphere.cart_service.dto.CartResponse;
import com.shopsphere.cart_service.dto.UpdateCartRequest;

import com.shopsphere.cart_service.entity.Cart;
import com.shopsphere.cart_service.entity.CartItem;

import com.shopsphere.cart_service.repository.CartItemRepository;
import com.shopsphere.cart_service.repository.CartRepository;

@Service
public class CartService {

    private static final Logger log =
            LoggerFactory.getLogger(CartService.class);

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductClient productClient,
            InventoryClient inventoryClient) {

        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
    }

    // =========================================
    // VALIDATE REQUEST
    // =========================================

    private void validateRequest(AddCartRequest request) {

        if (request.getUserEmail() == null ||
                request.getUserEmail().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User email is required"
            );
        }

        if (request.getProductId() == null ||
                request.getProductId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid product ID is required"
            );
        }

        if (request.getQuantity() == null ||
                request.getQuantity() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }
    }

    // =========================================
    // ADD PRODUCT TO CART
    // =========================================

    @Transactional
    public CartResponse addToCart(AddCartRequest request) {

        validateRequest(request);

        try {

            // STEP 1: Fetch product details

            ProductResponse product =
                    productClient.getProductById(
                            request.getProductId()
                    );

            if (product == null || product.getId() == null) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                );
            }

            // STEP 2: Find existing cart item

            CartItem existingItem = cartItemRepository
                    .findExistingProduct(
                            request.getUserEmail(),
                            product.getId()
                    )
                    .orElse(null);

            int existingQuantity = 0;

            if (existingItem != null) {
                existingQuantity = existingItem.getQuantity();
            }

            // STEP 3: Calculate total quantity safely

            int totalRequestedQuantity;

            try {
                totalRequestedQuantity = Math.addExact(
                        existingQuantity,
                        request.getQuantity()
                );
            } catch (ArithmeticException ex) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Requested quantity is too large"
                );
            }


            // STEP 4: Check inventory

            InventoryResponse inventory =
                    inventoryClient.checkStock(product.getId());

            if (inventory == null ||
                    inventory.getAvailableQuantity() == null) {

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Invalid response from Inventory Service"
                );
            }

            int availableQuantity =
                    inventory.getAvailableQuantity();


            // STEP 5: Validate stock

            if (totalRequestedQuantity > availableQuantity) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock. Available quantity: "
                                + availableQuantity
                                + ", requested total quantity: "
                                + totalRequestedQuantity
                );
            }

            // STEP 6: Find or create customer cart

            Cart cart = cartRepository
                    .findByUserEmail(request.getUserEmail())
                    .orElseGet(() ->
                            cartRepository.save(
                                    new Cart(request.getUserEmail())
                            )
                    );

            // STEP 7: Update existing item

            if (existingItem != null) {

                existingItem.setQuantity(totalRequestedQuantity);
                existingItem.setProductName(product.getName());
                existingItem.setPrice(product.getPrice());

                return convertToResponse(
                        cartItemRepository.save(existingItem)
                );
            }

            // STEP 8: Create new item

            CartItem newItem = new CartItem();

            newItem.setProductId(product.getId());
            newItem.setProductName(product.getName());
            newItem.setPrice(product.getPrice());
            newItem.setQuantity(request.getQuantity());

            cart.addItem(newItem);

            // STEP 9: Save item

            CartItem savedItem =
                    cartItemRepository.save(newItem);

            return convertToResponse(savedItem);

        } catch (ResponseStatusException ex) {

            throw ex;

        } catch (RestClientResponseException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Downstream service returned HTTP "
                            + ex.getStatusCode().value(),
                    ex
            );

        } catch (Exception ex) {

            log.error("Unexpected error while adding product to cart", ex);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to add product to cart",
                    ex
            );
        }
    }

    // =========================================
    // GET CUSTOMER CART
    // =========================================

    @Transactional(readOnly = true)
    public List<CartResponse> getCart(String userEmail) {

        if (userEmail == null || userEmail.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User email is required"
            );
        }

        return cartItemRepository
                .findByUserEmail(userEmail)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // =========================================
    // UPDATE CART ITEM
    // =========================================

    @Transactional
    public CartResponse updateCartItem(
            Long itemId,
            String userEmail,
            UpdateCartRequest request) {

        if (request.getQuantity() == null ||
                request.getQuantity() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }

        CartItem item = cartItemRepository
                .findCartItemByIdAndUserEmail(itemId, userEmail)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Cart item not found"
                        )
                );

        try {

            InventoryResponse inventory =
                    inventoryClient.checkStock(item.getProductId());

            if (inventory == null ||
                    inventory.getAvailableQuantity() == null) {

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Invalid response from Inventory Service"
                );
            }

            if (request.getQuantity() >
                    inventory.getAvailableQuantity()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock. Available quantity: "
                                + inventory.getAvailableQuantity()
                );
            }

            item.setQuantity(request.getQuantity());

            return convertToResponse(
                    cartItemRepository.save(item)
            );

        } catch (ResponseStatusException ex) {

            throw ex;

        } catch (RestClientResponseException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Inventory Service request failed",
                    ex
            );
        }
    }

    // =========================================
    // REMOVE ONE CART ITEM
    // =========================================

    @Transactional
    public void removeCartItem(
            Long itemId,
            String userEmail) {

        CartItem item = cartItemRepository
                .findCartItemByIdAndUserEmail(itemId, userEmail)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Cart item not found"
                        )
                );

        Cart cart = item.getCart();

        cart.removeItem(item);

        cartRepository.save(cart);
    }

    // =========================================
    // CLEAR COMPLETE CART
    // =========================================

    @Transactional
    public void clearCart(String userEmail) {

        if (userEmail == null || userEmail.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User email is required"
            );
        }

        cartItemRepository.deleteByCartUserEmail(userEmail);
    }

    // =========================================
    // CONVERT ENTITY TO RESPONSE
    // =========================================

    private CartResponse convertToResponse(CartItem item) {

        BigDecimal totalPrice = item.getPrice().multiply(
                BigDecimal.valueOf(item.getQuantity())
        );

        return new CartResponse(
                item.getId(),
                item.getCart().getUserEmail(),
                item.getProductId(),
                item.getProductName(),
                item.getPrice(),
                item.getQuantity(),
                totalPrice
        );
    }
}
