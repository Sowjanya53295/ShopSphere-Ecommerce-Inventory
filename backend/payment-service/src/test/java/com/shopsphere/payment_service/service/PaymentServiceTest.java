package com.shopsphere.payment_service.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import com.shopsphere.payment_service.client.OrderClient;
import com.shopsphere.payment_service.dto.OrderResponse;
import com.shopsphere.payment_service.dto.PaymentRequest;
import com.shopsphere.payment_service.dto.PaymentResponse;
import com.shopsphere.payment_service.entity.Payment;
import com.shopsphere.payment_service.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderClient orderClient;

    @InjectMocks
    private PaymentService paymentService;

    private PaymentRequest request;
    private OrderResponse order;

    @BeforeEach
    void setUp() {
        request = new PaymentRequest();
        request.setOrderId(10L);
        request.setAmount(new BigDecimal("1500.00"));
        request.setPaymentMethod("UPI");

        order = new OrderResponse();
        order.setId(10L);
        order.setUserEmail("customer@example.com");
        order.setTotalAmount(new BigDecimal("1500.00"));
        order.setStatus("PLACED");
    }

    private void prepareValidPayment() {
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        when(paymentRepository
                .findByOrderIdOrderByAttemptNumberDesc(10L))
                .thenReturn(List.of());

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment payment = invocation.getArgument(0);
                    payment.setId(100L);
                    return payment;
                });
    }

    private Payment existingPayment(String status, int attempt) {
        Payment payment = new Payment();
        payment.setId(50L);
        payment.setOrderId(10L);
        payment.setUserEmail("customer@example.com");
        payment.setAmount(new BigDecimal("1500.00"));
        payment.setPaymentMethod("UPI");
        payment.setPaymentStatus(status);
        payment.setAttemptNumber(attempt);
        payment.setTransactionId("TXN-OLD");
        return payment;
    }

    private ResponseStatusException expectStatus(
            HttpStatus expected,
            Runnable action) {

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, action::run);

        assertEquals(expected, exception.getStatusCode());
        return exception;
    }

    // CREATE PAYMENT

    @Test
    void createPaymentSuccessfully() {
        prepareValidPayment();

        PaymentResponse response = paymentService.createPayment(
                request, " customer@example.com ", "customer-token");

        assertNotNull(response);
        assertEquals(100L, response.getPaymentId());
        assertEquals(10L, response.getOrderId());
        assertEquals(new BigDecimal("1500.00"), response.getAmount());
        assertEquals("UPI", response.getPaymentMethod());
        assertEquals("SUCCESS", response.getPaymentStatus());
        assertTrue(response.getTransactionId().startsWith("TXN-"));

        verify(orderClient).markOrderAsPaid(10L, "UPI");
        verify(paymentRepository, times(2)).save(any(Payment.class));
    }

    @Test
    void createPaymentRejectsNullRequest() {
        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        null, "customer@example.com", "customer-token"));

        verifyNoInteractions(orderClient);
    }

    @Test
    void createPaymentRejectsBlankEmail() {
        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, " ", "customer-token"));
    }

    @Test
    void createPaymentRejectsMissingCustomerToken() {
        expectStatus(HttpStatus.UNAUTHORIZED,
                () -> paymentService.createPayment(
                        request, "customer@example.com", " "));
    }

    @Test
    void createPaymentRejectsNullOrderId() {
        request.setOrderId(null);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsNonPositiveOrderId() {
        request.setOrderId(0L);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsNullAmount() {
        request.setAmount(null);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsZeroAmount() {
        request.setAmount(BigDecimal.ZERO);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsNegativeAmount() {
        request.setAmount(new BigDecimal("-10.00"));

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsBlankPaymentMethod() {
        request.setPaymentMethod(" ");

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsUnsupportedPaymentMethod() {
        request.setPaymentMethod("CASH");

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentNormalizesPaymentMethod() {
        request.setPaymentMethod("  upi  ");
        prepareValidPayment();

        PaymentResponse response = paymentService.createPayment(
                request, "customer@example.com", "customer-token");

        assertEquals("UPI", response.getPaymentMethod());
        verify(orderClient).markOrderAsPaid(10L, "UPI");
    }

    @Test
    void createPaymentReturnsServiceUnavailableWhenOrderLookupFails() {
        when(orderClient.getOrder(10L, "customer-token"))
                .thenThrow(new RuntimeException("Order service unavailable"));

        expectStatus(HttpStatus.SERVICE_UNAVAILABLE,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPaymentRejectsMissingOrder() {
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(null);

        expectStatus(HttpStatus.NOT_FOUND,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsOrderWithMissingOwner() {
        order.setUserEmail(null);
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        expectStatus(HttpStatus.FORBIDDEN,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsDifferentOrderOwner() {
        order.setUserEmail("another@example.com");
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        expectStatus(HttpStatus.FORBIDDEN,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsAmountMismatch() {
        request.setAmount(new BigDecimal("2000.00"));
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsOrderWithNullTotal() {
        order.setTotalAmount(null);
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsOrderNotInPlacedStatus() {
        order.setStatus("CANCELLED");
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));
    }

    @Test
    void createPaymentRejectsAlreadySuccessfulAttempt() {
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        when(paymentRepository
                .findByOrderIdOrderByAttemptNumberDesc(10L))
                .thenReturn(List.of(existingPayment("SUCCESS", 1)));

        expectStatus(HttpStatus.CONFLICT,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));

        verify(paymentRepository, never()).save(any());
        verify(orderClient, never()).markOrderAsPaid(anyLong(), anyString());
    }

    @Test
    void createPaymentRejectsPendingAttempt() {
        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        when(paymentRepository
                .findByOrderIdOrderByAttemptNumberDesc(10L))
                .thenReturn(List.of(existingPayment("PENDING", 1)));

        expectStatus(HttpStatus.CONFLICT,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPaymentUsesNextAttemptNumberAfterFailedAttempt() {
        Payment previous = existingPayment("FAILED", 2);

        when(orderClient.getOrder(10L, "customer-token"))
                .thenReturn(order);

        when(paymentRepository
                .findByOrderIdOrderByAttemptNumberDesc(10L))
                .thenReturn(List.of(previous));

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment payment = invocation.getArgument(0);
                    payment.setId(101L);
                    return payment;
                });

        PaymentResponse response = paymentService.createPayment(
                request, "customer@example.com", "customer-token");

        assertEquals(101L, response.getPaymentId());

        org.mockito.ArgumentCaptor<Payment> captor =
                org.mockito.ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository, times(2)).save(captor.capture());

        assertEquals(3, captor.getAllValues().get(0).getAttemptNumber());
        assertEquals("SUCCESS",
                captor.getAllValues().get(1).getPaymentStatus());
    }

    @Test
    void createPaymentKeepsPendingWhenOrderConfirmationFails() {
        prepareValidPayment();

        doThrow(new RuntimeException("Order confirmation failed"))
                .when(orderClient).markOrderAsPaid(10L, "UPI");

        ResponseStatusException exception = expectStatus(
                HttpStatus.SERVICE_UNAVAILABLE,
                () -> paymentService.createPayment(
                        request, "customer@example.com", "customer-token"));

        assertTrue(exception.getReason().contains("PENDING"));
        assertTrue(exception.getReason().contains("TXN-"));

        org.mockito.ArgumentCaptor<Payment> captor =
                org.mockito.ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository, times(1)).save(captor.capture());

        assertEquals("PENDING",
                captor.getValue().getPaymentStatus());
    }

    // GET ALL PAYMENTS

    @Test
    void getAllPaymentsReturnsRepositoryResults() {
        List<Payment> payments = List.of(
                existingPayment("SUCCESS", 1),
                existingPayment("FAILED", 2));

        when(paymentRepository.findAll()).thenReturn(payments);

        assertEquals(2, paymentService.getAllPayments().size());
        verify(paymentRepository).findAll();
    }

    // GET PAYMENTS BY ORDER ID

    @Test
    void getPaymentsByOrderIdRejectsNullId() {
        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.getPaymentsByOrderId(
                        null, "customer@example.com", false));
    }

    @Test
    void getPaymentsByOrderIdRejectsInvalidId() {
        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.getPaymentsByOrderId(
                        0L, "customer@example.com", false));
    }

    @Test
    void adminCanGetPaymentsByOrderId() {
        List<Payment> payments = List.of(existingPayment("SUCCESS", 1));

        when(paymentRepository.findByOrderId(10L)).thenReturn(payments);

        assertEquals(payments,
                paymentService.getPaymentsByOrderId(10L, null, true));

        verify(paymentRepository).findByOrderId(10L);
    }

    @Test
    void customerCanGetOwnPaymentsByOrderId() {
        List<Payment> payments = List.of(existingPayment("SUCCESS", 1));

        when(paymentRepository
                .findByUserEmailIgnoreCaseAndOrderId(
                        "customer@example.com", 10L))
                .thenReturn(payments);

        assertEquals(payments,
                paymentService.getPaymentsByOrderId(
                        10L, "customer@example.com", false));
    }

    @Test
    void customerWithoutIdentityCannotGetPaymentsByOrderId() {
        assertThrows(AccessDeniedException.class,
                () -> paymentService.getPaymentsByOrderId(
                        10L, " ", false));
    }

    // GET PAYMENT BY ID

    @Test
    void getPaymentByIdRejectsNullId() {
        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.getPaymentById(
                        null, "customer@example.com", false));
    }

    @Test
    void getPaymentByIdRejectsInvalidId() {
        expectStatus(HttpStatus.BAD_REQUEST,
                () -> paymentService.getPaymentById(
                        -1L, "customer@example.com", false));
    }

    @Test
    void adminCanGetPaymentById() {
        Payment payment = existingPayment("SUCCESS", 1);

        when(paymentRepository.findById(50L))
                .thenReturn(Optional.of(payment));

        assertEquals(payment,
                paymentService.getPaymentById(50L, null, true));
    }

    @Test
    void adminGetsNotFoundForMissingPayment() {
        when(paymentRepository.findById(50L))
                .thenReturn(Optional.empty());

        expectStatus(HttpStatus.NOT_FOUND,
                () -> paymentService.getPaymentById(50L, null, true));
    }

    @Test
    void customerCanGetOwnPaymentById() {
        Payment payment = existingPayment("SUCCESS", 1);

        when(paymentRepository
                .findByIdAndUserEmailIgnoreCase(
                        50L, "customer@example.com"))
                .thenReturn(Optional.of(payment));

        assertEquals(payment,
                paymentService.getPaymentById(
                        50L, "customer@example.com", false));
    }

    @Test
    void customerCannotGetAnotherUsersPayment() {
        when(paymentRepository
                .findByIdAndUserEmailIgnoreCase(
                        50L, "customer@example.com"))
                .thenReturn(Optional.empty());

        expectStatus(HttpStatus.NOT_FOUND,
                () -> paymentService.getPaymentById(
                        50L, "customer@example.com", false));
    }

    @Test
    void customerWithoutIdentityCannotGetPaymentById() {
        assertThrows(AccessDeniedException.class,
                () -> paymentService.getPaymentById(
                        50L, " ", false));
    }
}