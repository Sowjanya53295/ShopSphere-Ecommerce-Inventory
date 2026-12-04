package com.shopsphere.cart_service.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.shopsphere.cart_service.client.InventoryClient;
import com.shopsphere.cart_service.client.ProductClient;
import com.shopsphere.cart_service.dto.AddCartRequest;
import com.shopsphere.cart_service.dto.CartResponse;
import com.shopsphere.cart_service.dto.InventoryResponse;
import com.shopsphere.cart_service.dto.ProductResponse;
import com.shopsphere.cart_service.dto.UpdateCartRequest;
import com.shopsphere.cart_service.entity.Cart;
import com.shopsphere.cart_service.entity.CartItem;
import com.shopsphere.cart_service.repository.CartItemRepository;
import com.shopsphere.cart_service.repository.CartRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductClient productClient;

    @Mock
    private InventoryClient inventoryClient;

    @InjectMocks
    private CartService cartService;

    private static final String EMAIL = "customer@example.com";
    private static final Long PRODUCT_ID = 1L;

    private ProductResponse product;
    private InventoryResponse inventory;
    private Cart cart;

    @BeforeEach
    void setUp() {
        product = new ProductResponse();
        product.setId(PRODUCT_ID);
        product.setName("Laptop");
        product.setPrice(new BigDecimal("50000.00"));

        inventory = new InventoryResponse(PRODUCT_ID, 10);

        cart = new Cart(EMAIL);
        cart.setId(1L);
    }

    private AddCartRequest addRequest(Long productId, Integer quantity) {
        AddCartRequest request = new AddCartRequest();
        request.setUserEmail(EMAIL);
        request.setProductId(productId);
        request.setQuantity(quantity);
        return request;
    }

    private UpdateCartRequest updateRequest(Integer quantity) {
        UpdateCartRequest request = new UpdateCartRequest();
        request.setQuantity(quantity);
        return request;
    }

    private CartItem createCartItem(Integer quantity) {
        CartItem item = new CartItem();
        item.setId(10L);
        item.setProductId(PRODUCT_ID);
        item.setProductName("Laptop");
        item.setPrice(new BigDecimal("50000.00"));
        item.setQuantity(quantity);
        cart.addItem(item);
        return item;
    }

    // ADD TO CART

    @Test
    void addToCartShouldAddNewProductSuccessfully() {
        when(productClient.getProductById(PRODUCT_ID)).thenReturn(product);
        when(cartItemRepository.findExistingProduct(EMAIL, PRODUCT_ID))
                .thenReturn(Optional.empty());
        when(inventoryClient.checkStock(PRODUCT_ID)).thenReturn(inventory);
        when(cartRepository.findByUserEmail(EMAIL)).thenReturn(Optional.of(cart));
        when(cartItemRepository.save(any(CartItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CartResponse response = cartService.addToCart(addRequest(PRODUCT_ID, 2));

        assertEquals(PRODUCT_ID, response.getProductId());
        assertEquals("Laptop", response.getProductName());
        assertEquals(2, response.getQuantity());
        assertEquals(new BigDecimal("100000.00"), response.getTotalPrice());

        verify(cartItemRepository).save(any(CartItem.class));
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void addToCartShouldIncreaseExistingProductQuantity() {
        CartItem existingItem = createCartItem(2);

        when(productClient.getProductById(PRODUCT_ID)).thenReturn(product);
        when(cartItemRepository.findExistingProduct(EMAIL, PRODUCT_ID))
                .thenReturn(Optional.of(existingItem));
        when(inventoryClient.checkStock(PRODUCT_ID)).thenReturn(inventory);
        when(cartRepository.findByUserEmail(EMAIL)).thenReturn(Optional.of(cart));
        when(cartItemRepository.save(existingItem)).thenReturn(existingItem);

        CartResponse response = cartService.addToCart(addRequest(PRODUCT_ID, 3));

        assertEquals(5, response.getQuantity());
        assertEquals(new BigDecimal("250000.00"), response.getTotalPrice());

        verify(cartItemRepository).save(existingItem);
    }

    @Test
    void addToCartShouldRejectBlankEmail() {
        AddCartRequest request = addRequest(PRODUCT_ID, 1);
        request.setUserEmail(" ");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(productClient, inventoryClient);
    }

    @Test
    void addToCartShouldRejectInvalidProductId() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(addRequest(0L, 1))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(productClient, inventoryClient);
    }

    @Test
    void addToCartShouldRejectInvalidQuantity() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(addRequest(PRODUCT_ID, 0))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(productClient, inventoryClient);
    }

    @Test
    void addToCartShouldRejectNullProductResponse() {
        when(productClient.getProductById(PRODUCT_ID)).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(addRequest(PRODUCT_ID, 1))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(inventoryClient);
    }

    @Test
    void addToCartShouldRejectInsufficientStock() {
        when(productClient.getProductById(PRODUCT_ID)).thenReturn(product);
        when(cartItemRepository.findExistingProduct(EMAIL, PRODUCT_ID))
                .thenReturn(Optional.empty());
        when(inventoryClient.checkStock(PRODUCT_ID))
                .thenReturn(new InventoryResponse(PRODUCT_ID, 2));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(addRequest(PRODUCT_ID, 3))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any(CartItem.class));
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void addToCartShouldRejectInvalidInventoryResponse() {
        when(productClient.getProductById(PRODUCT_ID)).thenReturn(product);
        when(cartItemRepository.findExistingProduct(EMAIL, PRODUCT_ID))
                .thenReturn(Optional.empty());
        when(inventoryClient.checkStock(PRODUCT_ID)).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(addRequest(PRODUCT_ID, 1))
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any(CartItem.class));
    }

    @Test
    void addToCartShouldRejectQuantityOverflow() {
        CartItem existingItem = createCartItem(Integer.MAX_VALUE);

        when(productClient.getProductById(PRODUCT_ID)).thenReturn(product);
        when(cartItemRepository.findExistingProduct(EMAIL, PRODUCT_ID))
                .thenReturn(Optional.of(existingItem));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.addToCart(addRequest(PRODUCT_ID, 1))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(inventoryClient);
        verify(cartItemRepository, never()).save(any(CartItem.class));
    }

    // GET CART

    @Test
    void getCartShouldReturnCustomerCartItems() {
        CartItem item = createCartItem(2);

        when(cartItemRepository.findByUserEmail(EMAIL))
                .thenReturn(List.of(item));

        List<CartResponse> responses = cartService.getCart(EMAIL);

        assertEquals(1, responses.size());
        assertEquals("Laptop", responses.get(0).getProductName());
        assertEquals(2, responses.get(0).getQuantity());
        assertEquals(new BigDecimal("100000.00"), responses.get(0).getTotalPrice());

        verify(cartItemRepository).findByUserEmail(EMAIL);
    }

    @Test
    void getCartShouldReturnEmptyListWhenCartIsEmpty() {
        when(cartItemRepository.findByUserEmail(EMAIL))
                .thenReturn(List.of());

        List<CartResponse> responses = cartService.getCart(EMAIL);

        assertTrue(responses.isEmpty());
    }

    @Test
    void getCartShouldRejectBlankEmail() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.getCart(" ")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(cartItemRepository);
    }

    // UPDATE CART ITEM

    @Test
    void updateCartItemShouldUpdateQuantitySuccessfully() {
        CartItem item = createCartItem(2);

        when(cartItemRepository.findCartItemByIdAndUserEmail(10L, EMAIL))
                .thenReturn(Optional.of(item));
        when(inventoryClient.checkStock(PRODUCT_ID)).thenReturn(inventory);
        when(cartItemRepository.save(item)).thenReturn(item);

        CartResponse response = cartService.updateCartItem(
                10L, EMAIL, updateRequest(4)
        );

        assertEquals(4, response.getQuantity());
        assertEquals(new BigDecimal("200000.00"), response.getTotalPrice());

        verify(cartItemRepository).save(item);
    }

    @Test
    void updateCartItemShouldRejectInvalidQuantity() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.updateCartItem(
                        10L, EMAIL, updateRequest(0)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(inventoryClient, cartItemRepository);
    }

    @Test
    void updateCartItemShouldRejectMissingItem() {
        when(cartItemRepository.findCartItemByIdAndUserEmail(10L, EMAIL))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.updateCartItem(
                        10L, EMAIL, updateRequest(2)
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(inventoryClient);
    }

    @Test
    void updateCartItemShouldRejectInsufficientStock() {
        CartItem item = createCartItem(2);

        when(cartItemRepository.findCartItemByIdAndUserEmail(10L, EMAIL))
                .thenReturn(Optional.of(item));
        when(inventoryClient.checkStock(PRODUCT_ID))
                .thenReturn(new InventoryResponse(PRODUCT_ID, 3));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.updateCartItem(
                        10L, EMAIL, updateRequest(5)
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(2, item.getQuantity());
        verify(cartItemRepository, never()).save(any(CartItem.class));
    }

    @Test
    void updateCartItemShouldRejectInvalidInventoryResponse() {
        CartItem item = createCartItem(2);

        when(cartItemRepository.findCartItemByIdAndUserEmail(10L, EMAIL))
                .thenReturn(Optional.of(item));
        when(inventoryClient.checkStock(PRODUCT_ID)).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.updateCartItem(
                        10L, EMAIL, updateRequest(3)
                )
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any(CartItem.class));
    }

    // REMOVE CART ITEM

    @Test
    void removeCartItemShouldRemoveItemFromCart() {
        CartItem item = createCartItem(2);

        when(cartItemRepository.findCartItemByIdAndUserEmail(10L, EMAIL))
                .thenReturn(Optional.of(item));
        when(cartRepository.save(cart)).thenReturn(cart);

        cartService.removeCartItem(10L, EMAIL);

        assertTrue(cart.getItems().isEmpty());
        assertNull(item.getCart());

        verify(cartRepository).save(cart);
    }

    @Test
    void removeCartItemShouldRejectMissingItem() {
        when(cartItemRepository.findCartItemByIdAndUserEmail(10L, EMAIL))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.removeCartItem(10L, EMAIL)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(cartRepository, never()).save(any(Cart.class));
    }

    // CLEAR CART

    @Test
    void clearCartShouldDeleteItemsForCustomer() {
        cartService.clearCart(EMAIL);

        verify(cartItemRepository).deleteByCartUserEmail(EMAIL);
    }

    @Test
    void clearCartShouldRejectBlankEmail() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cartService.clearCart(" ")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(cartItemRepository);
    }
}