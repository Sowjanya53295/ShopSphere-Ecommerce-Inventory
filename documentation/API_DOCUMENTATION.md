# ShopSphere - REST API Documentation

## Base URL

http://localhost:8080

All API requests are routed through Spring Cloud API Gateway.

## 1. Authentication APIs

Base path: /api/auth

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| POST | /api/auth/service-token | Service credentials |

### Customer Registration

Request:

{
  "fullName": "Demo Customer",
  "email": "customer@example.com",
  "password": "<CUSTOMER_PASSWORD>"
}

### Customer Login

Request:

{
  "email": "customer@example.com",
  "password": "<CUSTOMER_PASSWORD>"
}

## 2. Product APIs

Base path: /api/products

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/products | Public |
| GET | /api/products/{id} | Public |
| POST | /api/products | ADMIN |
| PUT | /api/products/{id} | ADMIN |
| DELETE | /api/products/{id} | ADMIN |

### Add Product

{
  "name": "Wireless Mouse",
  "description": "Wireless optical mouse",
  "price": 899.00,
  "quantity": 25
}

## 3. Cart APIs

Base path: /api/cart

All endpoints require CUSTOMER authentication.

| Method | Endpoint | Operation |
|---|---|---|
| POST | /api/cart/items | Add item |
| GET | /api/cart | View cart |
| PUT | /api/cart/items/{itemId} | Update item |
| DELETE | /api/cart/items/{itemId} | Remove item |
| DELETE | /api/cart | Clear cart |

### Add Cart Item

{
  "productId": 1,
  "quantity": 2
}

### Update Cart Item

{
  "quantity": 3
}

The customer email is obtained from the authenticated JWT.

## 4. Inventory APIs

Base path: /api/inventory

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/inventory | Public |
| GET | /api/inventory/product/{productId} | Public |
| GET | /api/inventory/product/{productId}/stock | Public |
| GET | /api/inventory/product/{productId}/check?quantity=2 | Public |
| GET | /api/inventory/transactions/product/{productId} | ADMIN |
| POST | /api/inventory/product/{productId}/initialize | ADMIN |
| PUT | /api/inventory/stock/reserve/{orderId}/{productId} | ORDER_SERVICE or ADMIN |
| PUT | /api/inventory/stock/reduce/{productId} | ORDER_SERVICE or ADMIN |
| PUT | /api/inventory/stock/add/{productId} | ADMIN |
| PUT | /api/inventory/stock/restore/{orderId}/{productId} | ORDER_SERVICE or ADMIN |
| PUT | /api/inventory/stock/fulfill/{orderId}/{productId} | ORDER_SERVICE or ADMIN |

### Stock Update Request

{
  "quantity": 5
}

## 5. Order APIs

Base path: /api/orders

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/orders | ADMIN |
| POST | /api/orders | Authenticated user |
| GET | /api/orders/{orderId} | Owner or ADMIN |
| GET | /api/orders/my | Authenticated user |
| PUT | /api/orders/{orderId}/cancel | Owner |
| PUT | /api/orders/{orderId}/status?status=PROCESSING | ADMIN |
| PUT | /api/orders/{orderId}/payment-confirmation?paymentMethod=UPI | PAYMENT_SERVICE |

### Place Order

Required headers:

Authorization: Bearer <CUSTOMER_JWT>
Idempotency-Key: checkout-demo-001

Request:

{
  "customerName": "Demo Customer",
  "phoneNumber": "9876543210",
  "addressLine": "10 Example Road",
  "city": "Hyderabad",
  "state": "Telangana",
  "postalCode": "500001",
  "country": "India",
  "paymentMethod": "COD"
}

The customer email is assigned by the backend from the JWT.

A completed checkout replay returns the existing order instead of creating a duplicate.

## 6. Payment APIs

Base path: /api/payments

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/payments | Authenticated user |
| POST | /api/payments/authorize | CUSTOMER |
| GET | /api/payments | ADMIN |
| GET | /api/payments/{paymentId} | Owner or ADMIN |
| GET | /api/payments/order/{orderId} | Owner or ADMIN |

### Create Payment

{
  "orderId": 1,
  "amount": 25000.00,
  "paymentMethod": "UPI"
}

### Demo Payment Authorization

{
  "amount": 25000.00,
  "paymentMethod": "UPI",
  "simulateFailure": false
}

Supported simulated payment methods:

- UPI
- CARD
- NET_BANKING

No real bank or payment gateway is connected.

## 7. Authentication

Protected customer and admin endpoints require:

Authorization: Bearer <JWT_ACCESS_TOKEN>

Service-to-service endpoints require an appropriate service JWT and role.

Never commit actual passwords, JWTs or client secrets to GitHub.

## 8. Common HTTP Status Codes

| Status | Meaning |
|---|---|
| 200 | Successful request |
| 201 | Resource created |
| 400 | Invalid request |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Resource not found |
| 409 | Business conflict |
| 500 | Internal server error |
| 502 | Downstream service failure |

## 9. Recommended Postman Testing

1. Register a customer.
2. Login and capture JWT.
3. Retrieve products.
4. Check inventory.
5. Add products to cart.
6. Update and retrieve cart.
7. Place an order with an Idempotency-Key.
8. View customer order history.
9. Retrieve payment information.
10. Test customer ownership restrictions.
11. Login as ADMIN and test administrative operations.

Use Postman environment variables for URLs and tokens. Never publish real credentials.

## 10. Related Documentation

- README.md
- ARCHITECTURE.md
- DATABASE_SCHEMA.md
- DATA_INTEGRITY_REPORT.md