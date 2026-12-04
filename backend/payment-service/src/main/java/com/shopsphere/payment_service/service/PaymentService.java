
package com.shopsphere.payment_service.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.shopsphere.payment_service.client.OrderClient;
import com.shopsphere.payment_service.dto.OrderResponse;
import com.shopsphere.payment_service.dto.PaymentRequest;
import com.shopsphere.payment_service.dto.PaymentResponse;
import com.shopsphere.payment_service.entity.Payment;
import com.shopsphere.payment_service.repository.PaymentRepository;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderClient orderClient;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderClient orderClient) {

        this.paymentRepository = paymentRepository;
        this.orderClient = orderClient;
    }

    // CREATE PAYMENT
    public PaymentResponse createPayment(
            PaymentRequest request,
            String userEmail,
            String customerToken) {

        // 1. Validate request
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment request is required");
        }

        // 2. Validate user email
        if (userEmail == null || userEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User email is required");
        }

        userEmail = userEmail.trim();

        // 3. Validate customer token
        if (customerToken == null || customerToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer authentication token is required");
        }

        // 4. Validate order ID
        if (request.getOrderId() == null ||
                request.getOrderId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order ID");
        }

        // 5. Validate amount
        if (request.getAmount() == null ||
                request.getAmount().signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment amount");
        }

        // 6. Validate payment method
        if (request.getPaymentMethod() == null ||
                request.getPaymentMethod().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment method is required");
        }

        String method =
                request.getPaymentMethod().trim().toUpperCase();

        if (!List.of("UPI", "CARD", "NET_BANKING")
                .contains(method)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment method");
        }

        // 7. Retrieve order using customer JWT
        OrderResponse order;

        try {
            order = orderClient.getOrder(
                    request.getOrderId(),
                    customerToken);

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to verify order");
        }

        if (order == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found");
        }

        // 8. Verify order ownership
        if (order.getUserEmail() == null ||
                !order.getUserEmail().trim()
                        .equalsIgnoreCase(userEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to pay for this order");
        }

        // 9. Verify payment amount
        if (order.getTotalAmount() == null ||
                order.getTotalAmount()
                        .compareTo(request.getAmount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount does not match order amount");
        }

        // 10. Verify order status
        if (!"PLACED".equalsIgnoreCase(order.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order is not eligible for payment. Current status: "
                            + order.getStatus());
        }

        // 11. Check previous payment attempts
        List<Payment> attempts =
                paymentRepository
                        .findByOrderIdOrderByAttemptNumberDesc(
                                request.getOrderId());

        if (!attempts.isEmpty()) {

            Payment latest = attempts.get(0);

            if ("SUCCESS".equalsIgnoreCase(
                    latest.getPaymentStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This order is already paid");
            }

            if ("PENDING".equalsIgnoreCase(
                    latest.getPaymentStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A payment attempt is already pending. "
                                + "Reconciliation is required.");
            }
        }

        // 12. Generate attempt number
        int attemptNumber = attempts.isEmpty()
                ? 1
                : attempts.get(0).getAttemptNumber() + 1;

        // 13. Create and persist PENDING payment
        Payment payment = new Payment();

        payment.setOrderId(request.getOrderId());
        payment.setUserEmail(userEmail);
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(method);
        payment.setAttemptNumber(attemptNumber);
        payment.setPaymentStatus("PENDING");

        payment.setTransactionId(
                "TXN-" + UUID.randomUUID());

        Payment savedPayment =
                paymentRepository.save(payment);

        // 14. Simulate successful payment
        // Demonstration only - not a real bank transaction.
        // Keep the record PENDING until order confirmation succeeds.

        // 15. Confirm order and send actual payment method
        try {
            orderClient.markOrderAsPaid(
                    request.getOrderId(),
                    method
            );

        } catch (Exception ex) {

            // Keep payment PENDING for reconciliation.
            // Do not incorrectly mark it SUCCESS or FAILED.
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Order confirmation failed. Payment remains "
                            + "PENDING and requires reconciliation. "
                            + "Transaction ID: "
                            + savedPayment.getTransactionId());
        }

        // 16. Mark payment SUCCESS only after order confirmation
        savedPayment.setPaymentStatus("SUCCESS");

        savedPayment =
                paymentRepository.save(savedPayment);

        // 17. Return payment response
        return new PaymentResponse(
                savedPayment.getId(),
                savedPayment.getOrderId(),
                savedPayment.getAmount(),
                savedPayment.getPaymentMethod(),
                savedPayment.getPaymentStatus(),
                savedPayment.getTransactionId());
    }

    // GET ALL PAYMENTS - ADMIN ONLY
    @Transactional(readOnly = true)
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    // GET PAYMENTS BY ORDER ID - OWNER OR ADMIN
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByOrderId(
            Long orderId,
            String userEmail,
            boolean isAdmin) {

        if (orderId == null || orderId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order ID");
        }

        if (isAdmin) {
            return paymentRepository.findByOrderId(orderId);
        }

        if (userEmail == null || userEmail.isBlank()) {
            throw new AccessDeniedException(
                    "User identity is required");
        }

        return paymentRepository
                .findByUserEmailIgnoreCaseAndOrderId(
                        userEmail,
                        orderId);
    }

    // GET PAYMENT BY ID - OWNER OR ADMIN
    @Transactional(readOnly = true)
    public Payment getPaymentById(
            Long paymentId,
            String userEmail,
            boolean isAdmin) {

        if (paymentId == null || paymentId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment ID");
        }

        if (isAdmin) {
            return paymentRepository.findById(paymentId)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Payment not found"));
        }

        if (userEmail == null || userEmail.isBlank()) {
            throw new AccessDeniedException(
                    "User identity is required");
        }

        return paymentRepository
                .findByIdAndUserEmailIgnoreCase(
                        paymentId,
                        userEmail)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Payment not found"));
    }
}
