
package com.shopsphere.cart_service.client;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.shopsphere.cart_service.dto.InventoryResponse;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("http://inventory-service")
                .build();
    }

    public InventoryResponse checkStock(Long productId) {

        try {
            InventoryResponse inventory = restClient.get()
                    .uri("/api/inventory/product/{productId}", productId)
                    .retrieve()
                    .body(InventoryResponse.class);

            if (inventory == null
                    || inventory.getProductId() == null
                    || !productId.equals(inventory.getProductId())
                    || inventory.getAvailableQuantity() == null
                    || inventory.getAvailableQuantity() < 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid response from Inventory Service"
                );
            }

            return inventory;

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Inventory not found for product ID: " + productId
            );

        } catch (ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Inventory Service is unavailable. Please try again later."
            );

        } catch (RestClientResponseException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Inventory Service returned HTTP "
                            + ex.getStatusCode().value()
            );
        }
    }
}
