
package com.shopsphere.product_service.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.shopsphere.product_service.dto.ProductRequest;
import com.shopsphere.product_service.dto.ProductResponse;
import com.shopsphere.product_service.entity.Product;
import com.shopsphere.product_service.exception.ProductNotFoundException;
import com.shopsphere.product_service.repository.ProductRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private ProductRequest createRequest() {
        ProductRequest request = new ProductRequest();
        request.setName("Laptop");
        request.setDescription("Gaming Laptop");
        request.setPrice(new BigDecimal("75000.00"));
        request.setQuantity(5);
        return request;
    }

    private Product createProduct(Long id) {
        Product product = new Product();
        product.setId(id);
        product.setName("Laptop");
        product.setDescription("Gaming Laptop");
        product.setPrice(new BigDecimal("75000.00"));
        product.setQuantity(5);
        product.setActive(true);
        product.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        return product;
    }

    @Test
    void addProductShouldSaveAndReturnProduct() {
        ProductRequest request = createRequest();

        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(1L);
            return product;
        });

        ProductResponse response = productService.addProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());

        Product savedProduct = captor.getValue();

        assertEquals("Laptop", savedProduct.getName());
        assertEquals("Gaming Laptop", savedProduct.getDescription());
        assertEquals(new BigDecimal("75000.00"), savedProduct.getPrice());
        assertEquals(5, savedProduct.getQuantity());
        assertTrue(savedProduct.isActive());

        assertEquals(1L, response.getId());
        assertEquals("Laptop", response.getName());
        assertEquals(new BigDecimal("75000.00"), response.getPrice());
        assertEquals(5, response.getQuantity());
    }

    @Test
    void getAllProductsShouldReturnProductList() {
        when(productRepository.findByActiveTrue())
                .thenReturn(List.of(createProduct(1L), createProduct(2L)));

        List<ProductResponse> responses = productService.getAllProducts();

        assertEquals(2, responses.size());
        assertEquals(1L, responses.get(0).getId());
        assertEquals(2L, responses.get(1).getId());
        assertEquals("Laptop", responses.get(0).getName());

        verify(productRepository).findByActiveTrue();
    }

    @Test
    void getAllProductsShouldReturnEmptyListWhenNoProductsExist() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of());

        List<ProductResponse> responses = productService.getAllProducts();

        assertTrue(responses.isEmpty());

        verify(productRepository).findByActiveTrue();
    }

    @Test
    void getProductByIdShouldReturnProductWhenFound() {
        when(productRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(createProduct(1L)));

        ProductResponse response = productService.getProductById(1L);

        assertEquals(1L, response.getId());
        assertEquals("Laptop", response.getName());
        assertEquals("Gaming Laptop", response.getDescription());
        assertEquals(new BigDecimal("75000.00"), response.getPrice());
        assertEquals(5, response.getQuantity());

        verify(productRepository).findByIdAndActiveTrue(1L);
    }

    @Test
    void getProductByIdShouldThrowWhenProductDoesNotExist() {
        when(productRepository.findByIdAndActiveTrue(99L))
                .thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.getProductById(99L)
        );

        assertEquals("Product not found with ID: 99", exception.getMessage());
    }

    @Test
    void updateProductShouldUpdateExistingProduct() {
        Product existingProduct = createProduct(1L);
        ProductRequest request = createRequest();
        request.setName("Updated Laptop");
        request.setPrice(new BigDecimal("80000.00"));
        request.setQuantity(8);

        when(productRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(existingProduct));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.updateProduct(1L, request);

        assertEquals("Updated Laptop", response.getName());
        assertEquals(new BigDecimal("80000.00"), response.getPrice());
        assertEquals(8, response.getQuantity());

        verify(productRepository).findByIdAndActiveTrue(1L);
        verify(productRepository).save(existingProduct);
    }

    @Test
    void updateProductShouldThrowWhenProductDoesNotExist() {
        when(productRepository.findByIdAndActiveTrue(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProduct(99L, createRequest())
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deleteProductShouldArchiveExistingProduct() {
        Product product = createProduct(1L);

        when(productRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        assertFalse(product.isActive());

        verify(productRepository).save(product);
        verify(productRepository, never()).delete(any(Product.class));
    }

    @Test
    void deleteProductShouldThrowWhenProductDoesNotExist() {
        when(productRepository.findByIdAndActiveTrue(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.deleteProduct(99L)
        );

        verify(productRepository, never()).save(any(Product.class));
    }
}
