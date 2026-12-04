
import { apiRequest } from './api';

// The backend identifies the customer using the JWT.
export async function getCart() {
  return apiRequest('/api/cart');
}

export async function addToCartAPI(productId, quantity = 1) {
  return apiRequest('/api/cart/items', {
    method: 'POST',
    body: {
      productId,
      quantity
    }
  });
}

export async function updateCartItemAPI(itemId, quantity) {
  return apiRequest(`/api/cart/items/${itemId}`, {
    method: 'PUT',
    body: { quantity }
  });
}

export async function removeCartItemAPI(itemId) {
  return apiRequest(`/api/cart/items/${itemId}`, {
    method: 'DELETE'
  });
}

export async function clearCartAPI() {
  return apiRequest('/api/cart', {
    method: 'DELETE'
  });
}
