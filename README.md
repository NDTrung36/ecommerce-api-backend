# E-Commerce Backend API

Spring Boot backend API for an e-commerce platform supporting authentication, product management, cart, checkout, order management, admin management, JWT security, Swagger documentation and Docker-based setup.

## Tech Stack

- Java 17
- Spring Boot 3
- Spring Web
- Spring Data JPA
- Spring Security
- JWT
- MySQL
- Lombok
- Validation
- Swagger/OpenAPI
- Docker
- Maven
- Postman

## Main Features

### Auth

- Register
- Login
- JWT authentication
- Role-based access control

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

## Business Highlights

- Backend does not trust price from client during checkout.
- Checkout runs in transaction.
- OrderItem stores product snapshot.
- Stock is deducted using atomic update to reduce overselling risk.
- Cancelling order restores stock.
- Soft delete for user/category/product.
- Admin cannot lock/delete themselves.
- Standardized error response.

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

## API Documentation

- Swagger UI: http://localhost:8080/swagger-ui/index.html

## How to Run Locally

Requirements:

- Java 17
- Maven
- MySQL 8.x

Create database:

```sql
CREATE DATABASE ecommerce_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Check `src/main/resources/application.yml`:

- host: `localhost`
- port: `3306`
- database: `ecommerce_db`

Before running the application locally, you must set the required environment variables. 
If `SPRING_DATASOURCE_PASSWORD` is not set, the app will fail to connect with an `Access denied` error.

PowerShell example:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/ecommerce_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="your_mysql_password"
$env:JWT_SECRET="local-dev-secret-key-must-be-at-least-32-characters"
$env:JWT_EXPIRATION_MS="86400000"
```

Run the application:

```bash
mvn spring-boot:run
```

**Note:** If you want to run the automated regression script (`docs/scripts/regression_test.ps1`), ensure the application is already running first.

## How to Run with Docker

The repository includes a Dockerfile and docker-compose setup.

Local mode keeps using MySQL on port `3306` from `application.yml`.

Docker mode uses a separate MySQL container mapped to host port `3307` to avoid conflicts with the local MySQL instance.

Start only MySQL:

```bash
docker compose up -d mysql
```

Start the full stack:

```bash
docker compose up -d --build
```

In Docker mode, the application connects to MySQL by service name:

```text
jdbc:mysql://mysql:3306/ecommerce_db
```

The app uses profile `docker` when started through docker-compose.

## Environment Variables

Create a local `.env` file from `.env.example`.

Example variables:

```env
MYSQL_DATABASE=ecommerce_db
MYSQL_ROOT_PASSWORD=change_me
MYSQL_PORT=3307

JWT_SECRET=change_me_to_a_long_secret_key_at_least_32_chars
JWT_EXPIRATION_MS=86400000
```

## Postman Collection

- `docs/postman/ecommerce-backend-api.postman_collection.json`

## Test Accounts

No default admin seed account is provided.

To grant `ROLE_ADMIN` for local development, run:

```sql
SELECT id FROM users WHERE email = 'user1@gmail.com';
SELECT id FROM roles WHERE name = 'ROLE_ADMIN';

INSERT IGNORE INTO user_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.name = 'ROLE_ADMIN'
WHERE u.email = 'user1@gmail.com';
```

## Git Commit Message

`refactor/docs: prepare project documentation and Postman collection`
