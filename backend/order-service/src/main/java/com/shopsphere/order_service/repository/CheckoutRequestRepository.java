
package com.shopsphere.order_service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.shopsphere.order_service.entity.CheckoutRequest;

@Repository
public interface CheckoutRequestRepository
        extends JpaRepository<CheckoutRequest, Long> {

    Optional<CheckoutRequest> findByUserEmailAndIdempotencyKey(
            String userEmail,
            String idempotencyKey
    );
}
