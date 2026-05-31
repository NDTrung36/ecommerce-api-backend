# E-commerce Backend API

Backend API for E-commerce project using Spring Boot 3, Spring Security, JWT, JPA and MySQL.

## Tech Stack
* Java 17
* Spring Boot 3
* Maven
* Spring Web
* Spring Data JPA
* Spring Security
* MySQL
* Lombok
* Validation
* Swagger/OpenAPI
* Docker
* Git/GitHub

## Project Structure
The project follows a feature-based package structure:
```
com.ndt.ecommerce
├── auth
├── user
├── role
├── category
├── product
├── cart
├── order
├── common
├── config
└── security
```

## Database Setup
The application connects to a local MySQL instance on port **3306**.

Alternatively, you can use Docker Compose (exposed on port **3307**):
```bash
docker-compose up -d
```
> **Note:** If using Docker, update `application.yml` datasource URL to port `3307`.

## Connecting to MySQL
```bash
mysql -u root -p
```
Enter the password configured for your MySQL instance.

## Running the Spring Boot App locally
Ensure the MySQL database is running, then use Maven to run the application:
```bash
mvn spring-boot:run
```
Or build the jar and run:
```bash
mvn clean package
java -jar target/ecommerce-0.0.1-SNAPSHOT.jar
```

## API Endpoints
- **Health Check API**: `GET http://localhost:8080/api/v1/health`
- **Swagger UI**: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

## Database Tables (Phase 2)
After running the application, Hibernate auto-creates the following tables:
- `users`, `roles`, `user_roles`
- `categories`, `products`
- `carts`, `cart_items`
- `orders`, `order_items`

## Development Progress
- [x] Phase 1: Project Setup & Configuration
- [x] Phase 2: Entity & Relationships
- [ ] Phase 3: Authentication & Authorization (JWT)
- [ ] Phase 4: Product Management
- [ ] Phase 5: Cart Management
- [ ] Phase 6: Order Processing & Checkout
