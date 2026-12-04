package com.shopsphere.payment_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.shopsphere.payment_service.dto.OrderResponse;

@Component
public class OrderClient {

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;

    public OrderClient(
            RestClient.Builder builder,
            ServiceTokenProvider serviceTokenProvider,
            @Value("${order.service.base-url:http://ORDER-SERVICE}") String orderServiceBaseUrl) {

        this.restClient = builder
                .baseUrl(orderServiceBaseUrl)
                .build();

        this.serviceTokenProvider = serviceTokenProvider;
    }

    // GET ORDER - FORWARD CUSTOMER JWT
    public OrderResponse getOrder(
            Long orderId,
            String customerToken) {

        try {

            return restClient.get()
                    .uri("/api/orders/{orderId}", orderId)
                    .header(
                            "Authorization",
                            "Bearer " + customerToken
                    )
                    .retrieve()
                    .body(OrderResponse.class);

        } catch (RestClientResponseException ex) {

            throw new IllegalStateException(
                    "Unable to retrieve order. HTTP "
                    + ex.getStatusCode().value()
                    + ": "
                    + ex.getResponseBodyAsString()
            );
        }
    }

    // CONFIRM PAYMENT - PAYMENT SERVICE JWT
    public void markOrderAsPaid(
            Long orderId,
            String paymentMethod) {

        try {

            restClient.put()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/orders/{orderId}/payment-confirmation")
                            .queryParam("paymentMethod", paymentMethod)
                            .build(orderId))
                    .header(
                            "Authorization",
                            "Bearer " + serviceTokenProvider.getAccessToken()
                    )
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException ex) {

            throw new IllegalStateException(
                    "Payment succeeded, but order update failed. HTTP "
                    + ex.getStatusCode().value()
                    + ": "
                    + ex.getResponseBodyAsString()
            );
        }
    }
}
