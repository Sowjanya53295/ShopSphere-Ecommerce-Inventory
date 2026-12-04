package com.shopsphere.order_service.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.shopsphere.order_service.dto.ProductResponse;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("http://PRODUCT-SERVICE")
                .build();
    }

    public ProductResponse getProduct(Long productId) {

        return restClient.get()
                .uri("/api/products/{id}", productId)
                .retrieve()
                .body(ProductResponse.class);
    }
}