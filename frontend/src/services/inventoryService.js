
import { apiRequest } from './api';

// Fetch all inventory records
export async function getAllInventory() {
  return apiRequest('/api/inventory');
}

// Fetch inventory for one product
export async function getInventoryByProductId(productId) {
  return apiRequest(`/api/inventory/product/${productId}`);
}

// Fetch available stock for one product
export async function getAvailableStock(productId) {
  return apiRequest(`/api/inventory/product/${productId}/stock`);
}

// Fetch stock transaction history for one product
export async function getInventoryTransactions(productId) {
  return apiRequest(`/api/inventory/transactions/product/${productId}`);
}
