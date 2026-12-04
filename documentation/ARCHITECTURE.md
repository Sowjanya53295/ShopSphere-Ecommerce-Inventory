# ShopSphere - Microservices Architecture

## Architecture Overview

ShopSphere is a full-stack e-commerce application built using React, Java, Spring Boot Microservices and MySQL.

## Microservices

| Service | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Central API routing |
| Auth Service | 8091 | Registration, login and JWT |
| Product Service | 8082 | Product catalogue |
| Inventory Service | 8083 | Stock management |
| Cart Service | 8084 | Shopping cart |
| Order Service | 8085 | Checkout and order management |
| Payment Service | 8086 | Simulated payment processing |
| Eureka | 8761 | Service discovery |

## Architecture Diagram

```mermaid
flowchart TB
    U["Customer / Admin"] --> UI["React Frontend"]
    UI --> GW["API Gateway :8080"]
    GW --> AUTH["Auth Service :8091"]
    GW --> PROD["Product Service :8082"]
    GW --> INV["Inventory Service :8083"]
    GW --> CART["Cart Service :8084"]
    GW --> ORD["Order Service :8085"]
    GW --> PAY["Payment Service :8086"]

    AUTHDB[("shopsphere_auth")]
    PRODDB[("product_db")]
    INVDB[("inventory_db")]
    CARTDB[("cart_db")]
    ORDDB[("order_db")]
    PAYDB[("payment_db")]

    AUTH --> AUTHDB
    PROD --> PRODDB
    INV --> INVDB
    CART --> CARTDB
    ORD --> ORDDB
    PAY --> PAYDB

    GW -.-> EUR["Eureka :8761"]