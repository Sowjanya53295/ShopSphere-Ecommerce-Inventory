
import { apiRequest } from './api';

// Fetch all products.
export async function getProducts() {
  return apiRequest('/api/products');
}

// Fetch one product by ID.
export async function getProductById(id) {
  if (!id) {
    throw new Error('Product ID is required.');
  }

  return apiRequest(`/api/products/${id}`);
}
