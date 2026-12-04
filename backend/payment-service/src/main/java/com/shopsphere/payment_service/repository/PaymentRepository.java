
package com.shopsphere.payment_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shopsphere.payment_service.entity.Payment;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    List<Payment> findByOrderId(Long orderId);

    List<Payment> findByOrderIdOrderByAttemptNumberDesc(
            Long orderId);

    List<Payment> findByUserEmailIgnoreCase(String userEmail);

    List<Payment> findByUserEmailIgnoreCaseAndOrderId(
            String userEmail,
            Long orderId);

    Optional<Payment> findByIdAndUserEmailIgnoreCase(
            Long paymentId,
            String userEmail);
}
