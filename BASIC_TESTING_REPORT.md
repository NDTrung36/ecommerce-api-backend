# E-commerce Backend API - Basic Testing Report

## 1. Overview
This report documents the implementation of the automated testing suite for the E-commerce Backend API. The testing suite focuses on basic unit testing for critical business logic and integration testing for web and security layers.

## 2. Test Configuration & Infrastructure
To ensure test stability, isolation, and fast execution, a dedicated test profile (`application-test.yml`) was configured.

*   **In-Memory Database**: Tests use an H2 in-memory database configured in MySQL compatibility mode. This provides high-speed execution without affecting development or production data.
*   **Disabled Scheduling**: Scheduled tasks (like `OrderTimeoutScheduler`) have been explicitly disabled during test execution via `app.scheduling.enabled=false` and `@ConditionalOnProperty` in `SchedulingConfig`. This prevents flaky tests caused by background threads modifying database states unexpectedly.
*   **MockMvc Integration**: Uses `@AutoConfigureMockMvc` alongside `@SpringBootTest` to test controllers and the Spring Security filter chain seamlessly without starting an actual Tomcat web server.

## 3. Unit Tests Summary

Unit tests were written using **JUnit 5** and **Mockito** (`@ExtendWith(MockitoExtension.class)`). They isolate the service layer from external dependencies (repositories, utilities) to test core business logic thoroughly.

### Tested Services & Rules

1.  **AuthServiceTest**:
    *   `register_success`: Validates successful user registration, password encoding, and default role assignment.
    *   `register_emailExists_shouldThrowException`: Ensures duplicate emails cannot be registered.
    *   `login_invalidCredentials_shouldThrowException`: Validates authentication rejection.
    *   `login_inactiveAccount_shouldThrowException`: Verifies locked or deleted users cannot log in.

2.  **ProductServiceTest**:
    *   `createProduct_success`: Tests product creation and category association.
    *   `updateProduct_success`: Validates updating existing products.
    *   `deleteProduct_success`: Ensures products are soft-deleted properly.

3.  **CartServiceTest**:
    *   `addItem_newProduct`: Validates adding a new item to the cart.
    *   `addItem_existingProduct`: Verifies quantity aggregation for existing cart items.
    *   `addItem_quantityExceedsStock`: Tests stock limit validation.
    *   `removeItem_notBelongToCurrentUserCart`: Prevents cross-user cart modifications.

4.  **OrderServiceTest**:
    *   `checkout_success_shouldCreateOrderAndClearCart`: Ensures a valid checkout creates an order and empties the cart.
    *   `checkout_outOfStock`: Ensures checkout fails if an item is out of stock.
    *   `checkout_emptyCart`: Verifies checkout fails if the cart is empty.
    *   `cancelMyOrder_pendingOrder`: Tests user-initiated order cancellation and stock restoration.
    *   `cancelMyOrder_cancelledOrder_shouldThrowBadRequestException`: Prevents cancelling an already cancelled order.
    *   `checkout_idempotency_retrySameKeySameHash`: Ensures retrying a checkout with the same `Idempotency-Key` and hash returns the previous order.
    *   `checkout_idempotency_sameKeyDifferentHash`: Ensures retrying a checkout with the same `Idempotency-Key` but different payload throws a `ConflictException`.

5.  **AdminOrderServiceTest**:
    *   `updateOrderStatus_pendingToConfirmed`: Verifies valid admin status transitions.
    *   `updateOrderStatus_pendingToDelivered`: Ensures invalid state jumps are prevented.
    *   `updateOrderStatus_cancel`: Validates that admin-cancelled orders restore product stock.
    *   `updatePaymentStatus`: Validates payment status updates and prevents backward transitions.

## 4. Integration Tests Summary

Integration tests use `@SpringBootTest` and `MockMvc` to verify the web layer, API endpoints, and Spring Security configurations.

1.  **HealthControllerTest**:
    *   Verifies the `/api/v1/health` endpoint is accessible without authentication and returns the correct JSON response format.

2.  **AuthControllerTest**:
    *   `register_invalidRequest`: Submits incomplete data to trigger `@Valid` annotations and verifies the `GlobalExceptionHandler` handles `MethodArgumentNotValidException` correctly.
    *   `usersMe_withoutToken`: Tests the `JwtAuthenticationEntryPoint` to ensure unauthorized access returns a standardized 401 JSON response instead of an HTML page.

3.  **SecurityExceptionTest**:
    *   `adminApi_withUserRole`: Uses `@WithMockUser(roles = "USER")` to access an admin endpoint (`/api/v1/admin/users`). Validates that `CustomAccessDeniedHandler` correctly captures the `AccessDeniedException` and returns a standardized 403 JSON response.
    *   *Note*: This currently tests the Spring Security authorization rules. E2E JWT token parsing and validation would require generating a real token in the test setup.

## 5. Current Scope & Limitations
*   **Idempotency Concurrency**: Concurrent access with the same `Idempotency-Key` was not tested due to the complexity of multi-threaded assertions in standard JUnit setups.
*   **Scheduler Logic**: The `OrderTimeoutScheduler` is disabled to prevent flakiness. Testing it would require `Awaitility` or similar tools and a customized test profile.
*   **End-to-End JWT**: The security integration tests simulate the authentication context via `@WithMockUser`. Full end-to-end JWT filter tests (generating a token and passing it in headers) could be added in future phases.

## 6. Test Execution Results
Based on the latest test run:
*   **Tests run**: 31
*   **Failures**: 0
*   **Errors**: 0
*   **Skipped**: 0
*   **Status**: BUILD SUCCESS

## 7. Conclusion
The testing suite successfully validates all primary business flows, exception handling, and security mechanisms without adding new features. The setup is highly maintainable and isolated from external dependencies, providing a strong foundation for future automated testing pipelines.
