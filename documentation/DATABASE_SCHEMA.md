# ShopSphere - Database Schema Documentation

**Database:** MySQL 8.0
**Architecture:** Microservices with database separation
**Inspected:** December 4, 2026

## 1. Overview

ShopSphere uses six MySQL databases. Each database belongs to a
specific business area or microservice.

| Database | Responsibility |
|---|---|
| shopsphere_auth | Customer accounts and service clients |
| product_db | Product catalogue |
| inventory_db | Stock and inventory transactions |
| cart_db | Customer shopping carts |
| order_db | Orders, order items and checkout idempotency |
| payment_db | Payment records and attempts |

## 2. Database Tables

### 2.1 Authentication Database - shopsphere_auth

**Table: users**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| name | varchar(255) | Not null |
| email | varchar(255) | Not null, unique |
| password | varchar(255) | Not null |
| role | varchar(255) | Not null |
| created_at | datetime(6) | Nullable |

The password column stores the encoded password, not the original
plain-text customer password.

**Table: service_clients**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| client_id | varchar(255) | Not null, unique |
| client_secret | varchar(255) | Not null |
| role | varchar(255) | Not null |
| enabled | bit(1) | Not null |

Service clients support authenticated communication between
backend microservices.

### 2.2 Product Database - product_db

**Table: products**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| name | varchar(150) | Not null |
| description | varchar(255) | Nullable |
| price | decimal(10,2) | Not null |
| quantity | int | Not null |
| available_quantity | int | Not null |
| active | tinyint(1) | Not null |
| created_at | datetime(6) | Nullable |
| updated_at | datetime(6) | Nullable |

Stores the product catalogue and product information.

### 2.3 Inventory Database - inventory_db

**Table: inventory**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| product_id | bigint | Not null, unique |
| quantity | int | Not null |
| available_quantity | int | Not null |
| reserved_quantity | int | Not null |
| version | bigint | Nullable |
| created_at | datetime(6) | Nullable |
| updated_at | datetime(6) | Nullable |

The version column supports optimistic locking.

Inventory balance invariant:

Total quantity = Available quantity + Reserved quantity

**Table: inventory_transactions**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| product_id | bigint | Nullable |
| order_id | bigint | Indexed |
| quantity | int | Nullable |
| transaction_type | varchar(255) | Nullable |
| previous_available_quantity | int | Nullable |
| new_available_quantity | int | Nullable |
| created_at | datetime(6) | Nullable |

This table records inventory activities such as:

- INIT
- ADD
- REDUCE
- RESERVE
- RESTORE
- FULFILL

The application uses product_id and order_id as references.
They are not enforced as database foreign keys.

**Historical snapshot tables**

The inspected database also contains:

- inventory_backup_20261203
- inventory_transactions_backup_20261203

These are historical backup tables, not part of the main
application entity model.

### 2.4 Cart Database - cart_db

**Table: carts**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| user_email | varchar(255) | Not null, unique |
| created_at | datetime(6) | Nullable |
| updated_at | datetime(6) | Nullable |

**Table: cart_items**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| cart_id | bigint | Not null, foreign key |
| product_id | bigint | Not null |
| product_name | varchar(255) | Not null |
| price | decimal(10,2) | Nullable |
| quantity | int | Not null |
| created_at | datetime(6) | Nullable |
| updated_at | datetime(6) | Nullable |

Foreign key:

cart_items.cart_id references carts.id

The additional table named cart also exists in the database.
Its application usage has not yet been verified.

### 2.5 Order Database - order_db

**Table: orders**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| user_email | varchar(255) | Not null |
| total_amount | decimal(12,2) | Not null |
| status | enum | Not null |
| payment_method | varchar(255) | Nullable |
| customer_name | varchar(255) | Nullable |
| phone_number | varchar(255) | Nullable |
| address_line | varchar(255) | Nullable |
| city | varchar(255) | Nullable |
| state | varchar(255) | Nullable |
| postal_code | varchar(255) | Nullable |
| country | varchar(255) | Nullable |
| created_at | datetime(6) | Nullable |

Order status values:

- PLACED
- CONFIRMED
- PROCESSING
- SHIPPED
- DELIVERED
- CANCELLED

**Table: order_items**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| order_id | bigint | Not null, foreign key |
| product_id | bigint | Not null |
| product_name | varchar(255) | Not null |
| price | decimal(12,2) | Not null |
| quantity | int | Not null |
| subtotal | decimal(12,2) | Not null |

Foreign key:

order_items.order_id references orders.id

**Table: checkout_requests**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| user_email | varchar(255) | Not null, indexed |
| idempotency_key | varchar(100) | Not null |
| order_id | bigint | Nullable |
| status | enum | Not null |
| created_at | datetime(6) | Not null |

Checkout status values:

- PROCESSING
- COMPLETED
- FAILED

This table supports idempotent checkout requests.

### 2.6 Payment Database - payment_db

**Table: payments**

| Column | Type | Constraint |
|---|---|---|
| id | bigint | Primary key |
| order_id | bigint | Not null, indexed |
| user_email | varchar(255) | Nullable |
| amount | decimal(12,2) | Not null |
| payment_method | varchar(255) | Not null |
| payment_status | varchar(255) | Not null |
| transaction_id | varchar(255) | Nullable, unique |
| attempt_number | int | Not null |
| created_at | datetime(6) | Nullable |
| updated_at | datetime(6) | Nullable |

The application uses order_id to associate payments with orders.

This association is not enforced by a MySQL foreign key.

Payment attempts are maintained separately from order records.

## 3. Database Relationships

The following are actual MySQL foreign-key relationships:

1. carts to cart_items: one cart can contain multiple cart items.
2. orders to order_items: one order can contain multiple order items.

Additional application-level relationships:

- Products are referenced by product_id in inventory.
- Products are referenced by product_id in cart_items.
- Products are referenced by product_id in order_items.
- Orders are referenced by order_id in payments.
- Orders are referenced by order_id in inventory_transactions.
- Users are identified by email in carts and orders.

These application-level references are not database-enforced
foreign keys in the inspected schema.

## 4. Database Design Considerations

- Each microservice owns its respective database.
- Customer passwords and service-client credentials must remain
  encoded or hashed in storage.
- Inventory uses optimistic locking through the version field.
- Checkout requests use idempotency keys to prevent duplicate
  checkout processing.
- Payment attempts are recorded separately from orders.
- Historical backup tables should not be included in a fresh
  application schema setup.

## 5. Important Data Integrity Notes

Refer to DATA_INTEGRITY_REPORT.md for the investigation of:

- Product 101 inventory discrepancy.
- Historical pending payments for Orders 21 and 22.
- Inventory concurrency test isolation.

These historical issues remain documented and must not be
silently corrected without reliable evidence.

## 6. Schema Limitations

This document reflects the database structure observed during
the December 4, 2026 inspection.

It does not represent a verified database migration or a
complete deployment-ready SQL installation script.

Before production deployment, review cross-service
referential integrity, the additional cart table, and the
authoritative source of product stock quantities.
