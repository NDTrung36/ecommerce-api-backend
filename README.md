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

## Running MySQL via Docker Compose
To start the MySQL database, run:
```bash
docker-compose up -d
```

## Running the Spring Boot App locally
Ensure the MySQL database is running, then use Maven wrapper or your IDE to run the application:
```bash
./mvnw spring-boot:run
```
Or build the jar and run:
```bash
./mvnw clean package
java -jar target/ecommerce-0.0.1-SNAPSHOT.jar
```

## API Endpoints
- **Health Check API**: `GET http://localhost:8080/api/v1/health`
- **Swagger UI**: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

## Upcoming Phases
- Phase 2: Entity & Relationships
- Phase 3: Authentication & Authorization (JWT)
- Phase 4: Product Management
- Phase 5: Cart Management
- Phase 6: Order Processing & Checkout
