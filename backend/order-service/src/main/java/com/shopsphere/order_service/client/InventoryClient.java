
package com.shopsphere.order_service.client;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.shopsphere.order_service.dto.InventoryResponse;
import com.shopsphere.order_service.dto.StockUpdateRequest;

@Component
public class InventoryClient {

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;

    public InventoryClient(
            RestClient.Builder builder,
            ServiceTokenProvider serviceTokenProvider) {

        this.restClient = builder
                .baseUrl("http://INVENTORY-SERVICE")
                .build();

        this.serviceTokenProvider = serviceTokenProvider;
    }

    public InventoryResponse getInventory(Long productId) {
        return restClient.get()
                .uri("/api/inventory/product/{productId}", productId)
                .retrieve()
                .body(InventoryResponse.class);
    }

    // Legacy reservation method
    public InventoryResponse reserveStock(
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/reserve/{productId}", productId)
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + serviceTokenProvider.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    // Order-linked reservation
    public InventoryResponse reserveStock(
            Long orderId,
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/reserve/{orderId}/{productId}",
                        orderId, productId)
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + serviceTokenProvider.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    public InventoryResponse reduceStock(
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/reduce/{productId}", productId)
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + serviceTokenProvider.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    public InventoryResponse addStock(
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/add/{productId}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    // Legacy restoration method
    public InventoryResponse restoreStock(
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/restore/{productId}", productId)
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + serviceTokenProvider.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    // Order-linked restoration
    public InventoryResponse restoreStock(
            Long orderId,
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/restore/{orderId}/{productId}",
                        orderId, productId)
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + serviceTokenProvider.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    public InventoryResponse fulfillStock(
            Long orderId,
            Long productId,
            Integer quantity) {

        return restClient.put()
                .uri("/api/inventory/stock/fulfill/{orderId}/{productId}",
                        orderId, productId)
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + serviceTokenProvider.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(quantity))
                .retrieve()
                .body(InventoryResponse.class);
    }

    public Boolean checkStock(
            Long productId,
            Integer quantity) {

        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/inventory/product/{productId}/check")
                        .queryParam("quantity", quantity)
                        .build(productId))
                .retrieve()
                .body(Boolean.class);
    }
}
