# E-Commerce Backend API

Spring Boot backend API for an e-commerce platform supporting authentication, product management, cart, checkout, order management, admin management, JWT security, Swagger documentation and Docker-based setup.

## Tech Stack

- Java 17
- Spring Boot 3
- Spring Web
- Spring Data JPA
- Spring Security 6
- JWT
- MySQL
- Lombok
- Validation
- Swagger/OpenAPI
- Docker / Docker Compose
- Maven
- JUnit 5 / Mockito / MockMvc
- PowerShell (for Regression Testing)
- Postman

## Main Features

### Auth
- Register & Login
- JWT authentication
- Role-based access control (USER / ADMIN)

### User
- View/update profile

### Product
- Category management
- Product CRUD
- Search/filter/pagination/sorting

### Cart
- Add item
- Update quantity
- Remove item
- Clear cart

### Order
- Checkout from cart
- Product snapshot in order item
- Atomic stock deduction
- Order history/detail
- Cancel order and restore stock
- Checkout Idempotency-Key

### Admin
- Admin category/product/user/order management
- Order status transition
- Payment status transition
- Lock/unlock/delete user

### System
- Global exception handling
- Standard API response
- Swagger docs
- Docker support
- Scheduled jobs

## Business Highlights

- **JWT + RBAC**: Secure authentication and role-based access control.
- **Product Search/Filter/Sorting**: Robust API for querying products with pagination.
- **Checkout Transaction**: Backend does not trust price from client during checkout and process runs in an ACID transaction.
- **OrderItem Snapshot**: Product details are snapshot into OrderItem to preserve historical accuracy.
- **Atomic Stock Deduction**: Stock is deducted using atomic SQL updates to eliminate overselling under concurrency.
- **Product OUT_OF_STOCK Handling**: Auto-mark product as OUT_OF_STOCK when stock reaches zero.
- **Idempotency-Key**: Implemented header `Idempotency-Key` to safely handle network retries without duplicating orders.
- **Scheduler Auto-Cancel**: Scheduled job automatically cancels unpaid bank transfer orders and restores stock if payment times out.
- **Testing Coverage**: Unit/Integration tests via JUnit 5 + MockMvc, backed by a comprehensive PowerShell regression script.

## Project Structure

```text
com.ndt.ecommerce
|-- auth
|-- user
|-- role
|-- category
|-- product
|-- cart
|-- order
|-- common
|-- config
`-- security
```

## Database Overview

- Core tables: `users`, `roles`, `user_roles`, `categories`, `products`, `carts`, `cart_items`, `orders`, `order_items`.
- Soft delete pattern implemented for User, Category, Product.

## API Documentation

- Swagger UI: http://localhost:8080/swagger-ui/index.html

## How to Run Locally

Requirements:

- Java 17
- Maven
- MySQL 8.x
- Docker (for Mode B and C)

Create database for local MySQL:

```sql
CREATE DATABASE ecommerce_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

There are 3 modes to run this application:

### Mode A: App local + MySQL local (Port 3306)

This mode relies on your own installed MySQL service running on port 3306. Maven does not automatically load `.env` files, so you must pass environment variables.

PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/ecommerce_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="<YOUR_LOCAL_MYSQL_PASSWORD>"
$env:JWT_SECRET="local-dev-secret-key-must-be-at-least-32-characters"
$env:JWT_EXPIRATION_MS="86400000"
$env:ORDER_PAYMENT_TIMEOUT_MINUTES="30"
$env:ORDER_PAYMENT_TIMEOUT_SCHEDULER_FIXED_RATE_MS="900000"

mvn spring-boot:run
```

### Mode B: App local + Docker MySQL (Port 3307)

This mode uses a Dockerized MySQL database exposed on host port `3307` to avoid conflict with your local MySQL `3306`.

1. Start Docker MySQL:
```bash
docker compose up -d mysql
```

2. Run App Locally:
```powershell
$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3307/ecommerce_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="change_me"
$env:JWT_SECRET="local-dev-secret-key-must-be-at-least-32-characters"
$env:JWT_EXPIRATION_MS="86400000"

mvn spring-boot:run
```

### Mode C: Full Docker App + MySQL

This mode containerizes both the Spring Boot app and the database. The app connects to the database via internal Docker network (`mysql:3306`).

```bash
docker compose down
docker compose up -d --build
docker compose logs -f app
```

> **Note on Ports:** 
> - Host port `3306` is usually reserved for local MySQL.
> - Docker MySQL exposes host port `3307` to avoid conflict.
> - In Full Docker mode, the app connects to `mysql:3306` (container port), not `localhost`.
> - The `.env` file is used by Docker Compose and is NOT automatically loaded by `mvn spring-boot:run`.

## Environment Variables

Create a local `.env` file from `.env.example`. This is primarily used by Docker Compose.

Do NOT commit your real passwords.

Example variables:

```env
MYSQL_DATABASE=ecommerce_db
MYSQL_ROOT_PASSWORD=change_me
MYSQL_PORT=3307

JWT_SECRET=change_me_to_a_long_secret_key_at_least_32_chars
JWT_EXPIRATION_MS=86400000
```

## How to Run Tests

### Unit and Integration Tests

Run Maven test goal:
```bash
mvn clean test
```
Tests are configured to use an H2 in-memory database automatically via the `application-test.yml` profile.

### Regression Script

After starting the application successfully (e.g. Mode A or Mode B), you can run the full end-to-end regression suite via PowerShell:

```powershell
.\docs\scripts\regression_test.ps1
```

By default, the script creates a mock admin and mock users. You can also override the admin credentials if you have predefined them. 

## Admin Setup

No default admin seed account is provided in the codebase to prevent security misconfigurations.
To grant `ROLE_ADMIN` for local development, run this SQL script on your database:

```sql
SELECT id FROM users WHERE email = 'user1@gmail.com';
SELECT id FROM roles WHERE name = 'ROLE_ADMIN';

INSERT IGNORE INTO user_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.name = 'ROLE_ADMIN'
WHERE u.email = 'user1@gmail.com';
```

## Error Response Format

All APIs follow a standard `ApiResponse` wrapper:

```json
{
  "success": false,
  "message": "Error description",
  "data": null,
  "errors": ["Validation error 1", "Validation error 2"]
}
```

## Remaining Limitations
- Payment gateway (e.g., VNPay, Stripe) not yet integrated; simulated as BANK_TRANSFER.
- Token blacklist / server-side invalidation on logout is not implemented.
- Scheduler lacks distributed lock (e.g. Redis) for multi-instance deployments.
- Deep stress testing for concurrent idempotency has not been performed extensively.

## Future Improvements
- Implement Redis for caching (products, categories) and distributed locks for the timeout scheduler.
- Integrate a real payment provider for order completion.
- Add Server-Sent Events (SSE) or WebSockets for real-time order status updates.
