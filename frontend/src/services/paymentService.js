
import { apiRequest } from './api';

// Authorize online payment before creating an order.
export async function authorizePayment(paymentData) {
  if (!paymentData?.amount || Number(paymentData.amount) <= 0) {
    throw new Error('A valid payment amount is required.');
  }

  if (!paymentData?.paymentMethod?.trim()) {
    throw new Error('Payment method is required.');
  }

  return apiRequest('/api/payments/authorize', {
    method: 'POST',
    body: {
      amount: paymentData.amount,
      paymentMethod: paymentData.paymentMethod,
      simulateFailure: Boolean(paymentData.simulateFailure)
    }
  });
}

// Create a payment for an existing order.
export async function initiatePayment(paymentData) {
  if (!paymentData?.orderId) {
    throw new Error('Order ID is required.');
  }

  if (!paymentData?.amount || Number(paymentData.amount) <= 0) {
    throw new Error('A valid payment amount is required.');
  }

  if (!paymentData?.paymentMethod?.trim()) {
    throw new Error('Payment method is required.');
  }

  return apiRequest('/api/payments', {
    method: 'POST',
    body: {
      orderId: paymentData.orderId,
      amount: paymentData.amount,
      paymentMethod: paymentData.paymentMethod
    }
  });
}

// Get payment records for an existing order.
export async function getPaymentsByOrderId(orderId) {
  if (!orderId) {
    throw new Error('Order ID is required.');
  }

  return apiRequest(`/api/payments/order/${orderId}`);
}
