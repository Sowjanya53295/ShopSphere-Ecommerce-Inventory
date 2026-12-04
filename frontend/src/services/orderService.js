import { apiRequest } from './api';

// Place a new order with an idempotency key.
export async function placeOrder(orderData, idempotencyKey) {
  if (!idempotencyKey || !idempotencyKey.trim()) {
    throw new Error('Checkout idempotency key is required.');
  }

  return apiRequest('/api/orders', {
    method: 'POST',
    headers: {
      'Idempotency-Key': idempotencyKey
    },
    body: orderData
  });
}

// Get orders belonging to the logged-in customer.
export async function getCustomerOrders() {
  return apiRequest('/api/orders/my');
}

// Get a single order by ID.
export async function getOrderById(orderId) {
  return apiRequest(`/api/orders/${orderId}`);
}

// Cancel an order.
export async function cancelOrder(orderId) {
  return apiRequest(`/api/orders/${orderId}/cancel`, {
    method: 'PUT'
  });
}

// Get all orders (admin only).
export async function getAllOrders() {
  return apiRequest('/api/orders');
}

// Update order status (admin only).
export async function updateOrderStatus(orderId, status) {
  return apiRequest(
    `/api/orders/${orderId}/status?status=${encodeURIComponent(status)}`,
    {
      method: 'PUT'
    }
  );
}