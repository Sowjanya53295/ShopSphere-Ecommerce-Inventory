# ShopSphere – E-Commerce Order & Inventory Management System

ShopSphere is a full-stack e-commerce application developed using Java, Spring Boot Microservices, React and MySQL.

It provides customer authentication, product catalogue management, shopping cart operations, inventory tracking, order processing and simulated payment processing.

## Features

### Customer
- Registration and login using JWT authentication.
- Browse products and view product details.
- Add, update and remove cart items.
- Checkout and place orders.
- View order history.
- Cancel eligible orders.

### Admin
- Admin authentication and role-based authorization.
- Product management.
- Inventory management.
- Order management.
- Order status updates.
- Payment administration.

### Backend capabilities
- Microservices architecture.
- API Gateway for centralized routing.
- Eureka service discovery.
- JWT authentication and service-to-service authentication.
- Inventory reservation and restoration.
- Optimistic locking.
- Checkout idempotency.
- Payment attempt tracking.

**Payment limitation:** UPI, CARD and NET_BANKING are simulated payment methods. No real bank or payment gateway is integrated.

## Application Screenshots

### Customer Application

| Home Page | Products Page |
|---|---|
| ![Home Page](screenshots/01-home-page.png) | ![Products Page](screenshots/02-products-page.png) |

| Product Details | Shopping Cart |
|---|---|
| ![Product Details](screenshots/03-product-details.png) | ![Shopping Cart](screenshots/04-shopping-cart.png) |

| Order Details | Login |
|---|---|
| ![Order Details](screenshots/05-order-details.png) | ![Login](screenshots/10-login-page.png) |

| Registration |
|---|
| ![Registration](screenshots/11-registration-page.png) |

### Admin Dashboard

| Dashboard | Product Management |
|---|---|
| ![Admin Dashboard](screenshots/06-admin-dashboard.png) | ![Admin Products](screenshots/07-admin-products.png) |

| Inventory Management | Inventory History |
|---|---|
| ![Admin Inventory](screenshots/08-admin-inventory.png) | ![Inventory History](screenshots/09-inventory-history.png) |

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, JavaScript, Vite 8 |
| Backend | Java, Spring Boot, Spring Security |
| Architecture | Microservices, REST APIs |
| API Routing | Spring Cloud Gateway |
| Discovery | Netflix Eureka |
| Database | MySQL 8 |
| Authentication | JWT, BCrypt |
| Build | Maven, npm |
| Testing | JUnit, Mockito, Postman |

## Microservices and Ports

| Service | Port |
|---|---:|
| API Gateway | 8080 |
| Auth Service | 8091 |
| Product Service | 8082 |
| Inventory Service | 8083 |
| Cart Service | 8084 |
| Order Service | 8085 |
| Payment Service | 8086 |
| Discovery Server | 8761 |

## Database Architecture

ShopSphere uses six separate MySQL databases:

- `shopsphere_auth`
- `product_db`
- `inventory_db`
- `cart_db`
- `order_db`
- `payment_db`

See [Database Schema](documentation/DATABASE_SCHEMA.md) for table structures and relationships.

## Project Structure

- `backend/` – Eight Spring Boot modules.
- `frontend/` – React application.
- `database/` – Database-related project files.
- `documentation/` – Project documentation.
- `screenshots/` – Project screenshots.
- `scripts/` – Supporting scripts.

## Prerequisites

- Java JDK 17 or compatible version required by the service Maven configuration.
- MySQL 8.
- Node.js and npm.
- Git.
- Postman (for API testing).

## Local Setup

### 1. Configure MySQL

Create the six application databases:

- `shopsphere_auth`
- `product_db`
- `inventory_db`
- `cart_db`
- `order_db`
- `payment_db`

Configure database credentials and other required secrets using environment variables. Consult each backend module's `application.properties` file.

Never commit real passwords, JWT secrets or service credentials.

### 2. Configure frontend

Navigate to `frontend/`.

Copy `.env.example` to `.env`.

The local development setting is:

`VITE_API_BASE_URL=http://localhost:8080`

Install dependencies using `npm install`.

### 3. Start backend services

Start Discovery Server first, followed by Auth, Product, Inventory, Cart, Order and Payment Services, and finally API Gateway.

From each service directory run:

`.\mvnw.cmd spring-boot:run`

Start each service in a separate terminal.

Eureka dashboard: http://localhost:8761

### 4. Start frontend

Navigate to `frontend/` and run:

- `npm install`
- `npm run dev`

Open the local development URL displayed by Vite.

## Testing

Backend tests can be executed separately in each service directory using:

`.\mvnw.cmd clean test`

Frontend production build:

`npm run build`

Postman can be used to verify authentication, products, inventory, cart, orders and payments.

## Security

- JWT-based customer authentication.
- Role-based access control.
- BCrypt password hashing.
- Service-to-service authentication.
- Customer resource ownership verification.
- Environment-based secret configuration.

## Documentation

- [System Architecture](documentation/ARCHITECTURE.md)
- [API Documentation](documentation/API_DOCUMENTATION.md)
- [Database Schema](documentation/DATABASE_SCHEMA.md)
- [Data Integrity Report](documentation/DATA_INTEGRITY_REPORT.md)

## Known Limitations

- Online payment methods are simulated.
- The application is configured primarily for local development.
- Product 101 has an unresolved historical inventory discrepancy.
- Two historical pending payment attempts for Orders 21 and 22 remain under investigation.

See the data integrity report for details.

## Future Enhancements

- Real payment gateway integration.
- Docker containerization.
- AWS or cloud deployment.
- CI/CD pipeline.
- Centralized logging and monitoring.
- Automated database migrations.
- Production deployment hardening.

## Project Status

Core application development, backend testing, frontend production build, and major functional testing have been completed.

The project source code and documentation are published on GitHub.

The application currently supports local development and uses simulated payment processing. Production deployment, real payment gateway integration, and additional security hardening remain future enhancements.

---

**ShopSphere – E-Commerce Order & Inventory Management System**
