# Project Documentation Report

## A. File Da Tao/Sua

- `README.md`
- `.env.example`
- `docker-compose.yml`
- `Dockerfile`
- `src/main/resources/application.yml`
- `src/main/resources/application-docker.yml`
- `src/main/java/com/ndt/ecommerce/config/OpenApiConfig.java`
- `docs/API_SUMMARY.md`
- `docs/postman/ecommerce-backend-api.postman_collection.json`

## B. README Da Bo Sung

- Project title, description, tech stack, and main features.
- Business highlights for checkout, order snapshot, atomic stock deduction, cancel restore stock, soft delete, and standardized error response.
- Project structure for the main packages.
- Swagger UI URL.
- Local run guide using MySQL local on port `3306`.
- Docker run guide with separate Docker MySQL on host port `3307`.
- Environment variables section with `.env.example`.
- Postman collection path.
- Test account guidance without assuming a seeded admin account.
- SQL example to grant `ROLE_ADMIN` locally.
- Suggested git commit message.

## C. Docker/Application Profile Config

- `application.yml` keeps the local datasource on `jdbc:mysql://localhost:3306/ecommerce_db`.
- `application.yml` now reads datasource and JWT values from environment variables with safe local defaults.
- `application-docker.yml` uses `jdbc:mysql://mysql:3306/ecommerce_db` so the app container connects to the MySQL service by name.
- `docker-compose.yml` runs:
  - `mysql` on host port `3307`
  - optional `app` service with `SPRING_PROFILES_ACTIVE=docker`
- `Dockerfile` is a multi-stage build:
  - Maven build stage
  - Java 17 JRE runtime stage

## D. Swagger Da Kiem Tra Chua

- Yes.
- Swagger title: `E-commerce Backend API`
- Version: `v1.0.0`
- Description updated to match the project scope.
- Bearer JWT security scheme is configured.
- Swagger UI opened successfully at:
  - `http://localhost:8080/swagger-ui/index.html`

## E. Postman Collection Gồm

- `Auth`
  - Register
  - Login
  - Login Admin
- `User Profile`
  - Get my profile
  - Update my profile
- `Admin Users`
  - Get admin users
  - Lock user
  - Unlock user
  - Delete user
- `Categories`
  - Public list categories
  - Admin create category
  - Admin update category
  - Admin delete category
- `Products`
  - Public list products
  - Public product detail
  - Admin create product
  - Admin update product
  - Product search/filter
- `Cart`
  - Get cart
  - Add item
  - Update item
  - Remove item
  - Clear cart
- `Orders`
  - Checkout
  - My orders
  - Order detail
  - Cancel order
- `Admin Orders`
  - List orders
  - Order detail
  - Update order status
  - Update payment status

## F. Local Run Dung MySQL Local 3306 Nhu The nao

- `src/main/resources/application.yml` keeps `localhost:3306` as the default datasource host/port.
- The local datasource database name remains `ecommerce_db`.
- Local run command:
  - `mvn spring-boot:run`
- The local Spring Boot run succeeded against the local MySQL instance.

## G. Docker Mode Su Dung Nhu The nao

- `docker compose up -d mysql` starts only MySQL on host port `3307`.
- App in Docker uses `SPRING_PROFILES_ACTIVE=docker`.
- App container connects to `mysql:3306`, not `localhost`.
- Docker MySQL image was set to `mysql:8.4` to match the existing data volume and avoid downgrade errors.
- `docker compose config` succeeded after removing the obsolete `version` field.

## H. Ket Qua Test

- `mvn spring-boot:run`
  - PASS.
  - App started on port `8080`.
  - Health and Swagger endpoints were reachable.
- `Swagger UI`
  - PASS.
  - `http://localhost:8080/swagger-ui/index.html`
- `Health check`
  - PASS.
  - `GET http://localhost:8080/api/v1/health`
- `Login`
  - PASS.
  - Registered a temporary user, then logged in successfully at `POST http://localhost:8080/api/v1/auth/login`
- `Postman collection import`
  - PASS.
  - `docs/postman/ecommerce-backend-api.postman_collection.json` validated successfully with `ConvertFrom-Json`
- `docker compose config`
  - PASS.
- `docker compose up -d mysql`
  - PASS.
  - MySQL container reached healthy state on host port `3307`

## I. Git Commit De Xuat

```bash
git add .
git commit -m "docs: prepare project documentation and Postman collection"
```
