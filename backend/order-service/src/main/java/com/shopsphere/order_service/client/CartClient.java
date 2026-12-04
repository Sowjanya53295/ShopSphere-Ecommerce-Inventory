
package com.shopsphere.order_service.client;

import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.shopsphere.order_service.dto.CartItemResponse;
import com.shopsphere.order_service.exception.CartServiceException;

@Component
public class CartClient {

    private final RestClient restClient;

    public CartClient(RestClient.Builder builder) {

        this.restClient = builder
                .baseUrl("http://cart-service")
                .build();
    }

    // GET CUSTOMER CART
    public List<CartItemResponse> getCart(
            String userEmail,
            String customerToken) {

        try {

            List<CartItemResponse> response =
                    restClient.get()
                    .uri("/api/cart")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + customerToken
                    )
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(
                            new ParameterizedTypeReference<
                                    List<CartItemResponse>>() {}
                    );

            if (response == null) {
                return List.of();
            }

            return response;

        } catch (RestClientException ex) {

            throw new CartServiceException(
                    "Unable to retrieve customer cart",
                    ex
            );
        }
    }

    // CLEAR CUSTOMER CART
    public void clearCart(
            String userEmail,
            String customerToken) {

        try {

            restClient.delete()
                    .uri("/api/cart")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + customerToken
                    )
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientException ex) {

            throw new CartServiceException(
                    "Unable to clear customer cart",
                    ex
            );
        }
    }
}
