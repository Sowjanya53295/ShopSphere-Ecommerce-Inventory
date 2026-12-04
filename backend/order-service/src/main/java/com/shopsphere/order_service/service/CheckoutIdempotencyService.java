
package com.shopsphere.order_service.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.shopsphere.order_service.entity.CheckoutRequest;
import com.shopsphere.order_service.entity.CheckoutRequest.CheckoutStatus;
import com.shopsphere.order_service.repository.CheckoutRequestRepository;

@Service
public class CheckoutIdempotencyService {

    private final CheckoutRequestRepository repository;

    public CheckoutIdempotencyService(
            CheckoutRequestRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CheckoutRequest createRequest(
            String userEmail,
            String idempotencyKey) {

        CheckoutRequest checkoutRequest = new CheckoutRequest();

        checkoutRequest.setUserEmail(userEmail);
        checkoutRequest.setIdempotencyKey(idempotencyKey);
        checkoutRequest.setStatus(CheckoutStatus.PROCESSING);
        checkoutRequest.setCreatedAt(LocalDateTime.now());

        return repository.saveAndFlush(checkoutRequest);
    }

    @Transactional(readOnly = true)
    public CheckoutRequest findRequest(
            String userEmail,
            String idempotencyKey) {

        return repository
                .findByUserEmailAndIdempotencyKey(
                        userEmail,
                        idempotencyKey)
                .orElse(null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(Long requestId, Long orderId) {

        CheckoutRequest checkoutRequest = repository.findById(requestId)
                .orElseThrow(() -> new IllegalStateException(
                        "Checkout request not found"));

        checkoutRequest.setOrderId(orderId);
        checkoutRequest.setStatus(CheckoutStatus.COMPLETED);

        repository.save(checkoutRequest);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long requestId) {

        CheckoutRequest checkoutRequest = repository.findById(requestId)
                .orElseThrow(() -> new IllegalStateException(
                        "Checkout request not found"));

        checkoutRequest.setStatus(CheckoutStatus.FAILED);

        repository.save(checkoutRequest);
    }
}
