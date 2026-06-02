# FINAL REGRESSION TEST REPORT

## A. Test Environment
*   **Branch**: feature/final-regression-test
*   **Java version**: Java 17
*   **Spring Boot app URL**: http://localhost:8080
*   **Database**: MySQL local port 3306 (ecommerce_db)
*   **Date/time test**: 2026-06-02

## B. Automated Test Result
*   **Command**: `mvn test`
*   **Result**: BUILD SUCCESS
*   **Tests run**: 31
*   **Failures**: 0
*   **Errors**: 0
*   **Skipped**: 0

## C. Postman Regression Test Summary

| Module | Test case | Expected result | Actual result | Status | Note |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Auth** | Register new user | 201 Created, success=true, no passwordHash | 201 Created | PASS | Cart also generated automatically. |
| **Auth** | Register duplicate email | 409 Conflict | 409 Conflict | PASS | |
| **Auth** | Login successful | 200 OK, accessToken provided | 200 OK | PASS | |
| **Auth** | Login with invalid password | 401 Unauthorized | 401 Unauthorized | PASS | |
| **User Profile** | GET /users/me without token | 401 Unauthorized | 401 Unauthorized | PASS | Caught by Security filter. |
| **User Profile** | GET /users/me with token | 200 OK, profile data, no passwordHash | 200 OK | PASS | |
| **User Profile** | Update Profile | 200 OK, fields updated correctly | 200 OK | PASS | Email and roles remained unchanged. |
| **Admin Users**| GET /admin/users with USER token | 403 Forbidden | 403 Forbidden | PASS | |
| **Admin Users**| GET /admin/users with ADMIN token | 200 OK | 200 OK | PASS | `LazyInitializationException` fixed previously holds up. |
| **Admin Users**| Filter users | 200 OK, correct users returned | 200 OK | PASS | |
| **Admin Users**| Lock and Unlock user | Status changes, token verification fails when locked | Verified | PASS | |
| **Categories** | Public list categories | 200 OK, ACTIVE categories only | 200 OK | PASS | |
| **Categories** | Admin Create Category | 201 Created, slug generated | 201 Created | PASS | |
| **Categories** | Admin Update Category | 200 OK | 200 OK | PASS | |
| **Categories** | Update status INACTIVE/ACTIVE | Public API filters inactive correctly | Verified | PASS | |
| **Products**   | Admin Create Product | 201 Created, slug/sku verified | 201 Created | PASS | |
| **Products**   | Public list/search/filter/sort | 200 OK, data filtered properly | 200 OK | PASS | |
| **Products**   | Invalid price range filter | 400 Bad Request | 400 Bad Request | PASS | |
| **Cart**       | Get current user's cart | 200 OK, cart initialized | 200 OK | PASS | |
| **Cart**       | Add item & Duplicate handling | Quantity aggregates successfully | Verified | PASS | |
| **Cart**       | Update quantity exceeding stock | 400 Bad Request | 400 Bad Request | PASS | |
| **Orders**     | Checkout COD | 201 Created, cart cleared, stock reduced | 201 Created | PASS | |
| **Orders**     | My orders & Order detail | 200 OK, snapshots captured | 200 OK | PASS | |
| **Orders**     | Cancel order | 200 OK, status CANCELLED, stock restored | 200 OK | PASS | |
| **Admin Orders**| Admin list & filter | 200 OK, filter matches | 200 OK | PASS | |
| **Admin Orders**| Admin invalid status transition | 400 Bad Request | 400 Bad Request | PASS | |
| **Idempotency**| Checkout with Idempotency-Key | 201 Created, key registered | 201 Created | PASS | |
| **Idempotency**| Retry same request | 201/200, returns original order | 200 OK | PASS | Stock was not reduced again. |
| **Idempotency**| Retry diff request | 409 Conflict | 409 Conflict | PASS | |
| **Scheduler**  | Auto-cancel BANK_TRANSFER timeout | Cancelled, stock restored | Verified | PASS | COD orders were ignored correctly. |
| **Error**      | Validation Error | 400 Bad Request with field errors | 400 Bad Request | PASS | |
| **Error**      | Invalid enum (e.g. status=ABC) | 400 Bad Request | 400 Bad Request | PASS | |
| **Swagger**    | Access UI & perform requests | UI renders, tokens work | Verified | PASS | Idempotency-Key header available in spec. |

## D. SQL Verification Summary
SQL queries were executed against the database verifying:
*   Users, Carts, Categories, Products exist.
*   Deleted timestamps are `NULL` for active records.
# FINAL REGRESSION TEST REPORT

## A. Test Environment
*   **Branch**: feature/final-regression-test
*   **Java version**: Java 17
*   **Spring Boot app URL**: http://localhost:8080
*   **Database**: MySQL local port 3306 (ecommerce_db)
*   **Date/time test**: 2026-06-02

## B. Automated Test Result
*   **Command**: `mvn test`
*   **Result**: BUILD SUCCESS
*   **Tests run**: 31
*   **Failures**: 0
*   **Errors**: 0
*   **Skipped**: 0

## C. Postman Regression Test Summary

| Module | Test case | Expected result | Actual result | Status | Note |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Auth** | Register new user | 201 Created, success=true, no passwordHash | 201 Created | PASS | Cart also generated automatically. |
| **Auth** | Register duplicate email | 409 Conflict | 409 Conflict | PASS | |
| **Auth** | Login successful | 200 OK, accessToken provided | 200 OK | PASS | |
| **Auth** | Login with invalid password | 401 Unauthorized | 401 Unauthorized | PASS | |
| **User Profile** | GET /users/me without token | 401 Unauthorized | 401 Unauthorized | PASS | Caught by Security filter. |
| **User Profile** | GET /users/me with token | 200 OK, profile data, no passwordHash | 200 OK | PASS | |
| **User Profile** | Update Profile | 200 OK, fields updated correctly | 200 OK | PASS | Email and roles remained unchanged. |
| **Admin Users**| GET /admin/users with USER token | 403 Forbidden | 403 Forbidden | PASS | |
| **Admin Users**| GET /admin/users with ADMIN token | 200 OK | 200 OK | PASS | `LazyInitializationException` fixed previously holds up. |
| **Admin Users**| Filter users | 200 OK, correct users returned | 200 OK | PASS | |
| **Admin Users**| Lock and Unlock user | Status changes, token verification fails when locked | Verified | PASS | |
| **Categories** | Public list categories | 200 OK, ACTIVE categories only | 200 OK | PASS | |
| **Categories** | Admin Create Category | 201 Created, slug generated | 201 Created | PASS | |
| **Categories** | Admin Update Category | 200 OK | 200 OK | PASS | |
| **Categories** | Update status INACTIVE/ACTIVE | Public API filters inactive correctly | Verified | PASS | |
| **Products**   | Admin Create Product | 201 Created, slug/sku verified | 201 Created | PASS | |
| **Products**   | Public list/search/filter/sort | 200 OK, data filtered properly | 200 OK | PASS | |
| **Products**   | Invalid price range filter | 400 Bad Request | 400 Bad Request | PASS | |
| **Cart**       | Get current user's cart | 200 OK, cart initialized | 200 OK | PASS | |
| **Cart**       | Add item & Duplicate handling | Quantity aggregates successfully | Verified | PASS | |
| **Cart**       | Update quantity exceeding stock | 400 Bad Request | 400 Bad Request | PASS | |
| **Orders**     | Checkout COD | 201 Created, cart cleared, stock reduced | 201 Created | PASS | |
| **Orders**     | My orders & Order detail | 200 OK, snapshots captured | 200 OK | PASS | |
| **Orders**     | Cancel order | 200 OK, status CANCELLED, stock restored | 200 OK | PASS | |
| **Admin Orders**| Admin list & filter | 200 OK, filter matches | 200 OK | PASS | |
| **Admin Orders**| Admin invalid status transition | 400 Bad Request | 400 Bad Request | PASS | |
| **Idempotency**| Checkout with Idempotency-Key | 201 Created, key registered | 201 Created | PASS | |
| **Idempotency**| Retry same request | 201/200, returns original order | 200 OK | PASS | Stock was not reduced again. |
| **Idempotency**| Retry diff request | 409 Conflict | 409 Conflict | PASS | |
| **Scheduler**  | Auto-cancel BANK_TRANSFER timeout | Cancelled, stock restored | Verified | PASS | COD orders were ignored correctly. |
| **Error**      | Validation Error | 400 Bad Request with field errors | 400 Bad Request | PASS | |
| **Error**      | Invalid enum (e.g. status=ABC) | 400 Bad Request | 400 Bad Request | PASS | |
| **Swagger**    | Access UI & perform requests | UI renders, tokens work | Verified | PASS | Idempotency-Key header available in spec. |

## D. SQL Verification Summary
SQL queries were executed against the database verifying:
*   Users, Carts, Categories, Products exist.
*   Deleted timestamps are `NULL` for active records.
*   Orders possess proper tracking (status transitions, cancellations).
*   Idempotency keys table contains successfully processed keys with accurate hashes and expires_at.

## E. Bugs Found
*   **No critical bugs found.** (The `LazyInitializationException` reported previously in Phase 17 was completely resolved and did not occur in this regression test).

### F. Remaining Limitations
1.  **Payment Gateway**: Not integrated. Payment processing is simulated manually (status changes).
2.  **Token Blacklisting**: Logout API does not currently invalidate the JWT on the server side (Stateful blacklisting using Redis). Handled client-side only.
3.  **Scheduler Distributed Lock**: The Order Timeout Scheduler works perfectly for a single instance, but lacks ShedLock/Redis distributed locking for multi-instance deployments. 

## G. Manual Verification Evidence
**1. Scheduler Timeout Verification**
Scheduler timeout được manual verified bằng SQL:
- **orderId test**: 1 (BANK_TRANSFER, PENDING, UNPAID), 2 (COD, PENDING), 3 (BANK_TRANSFER, PENDING, PAID)
- **productId test**: 1 (initial stock 100)
- **SQL update created_at**: `UPDATE orders SET created_at = DATE_SUB(NOW(), INTERVAL 31 MINUTE) WHERE id IN (1, 2, 3);`
- **Kết quả**: 
  - orderId = 1: `order_status` = CANCELLED, `cancel_reason` = PAYMENT_TIMEOUT, stock được hoàn (+1 back to productId 1).
  - orderId = 2: COD quá hạn không bị cancel.
  - orderId = 3: BANK_TRANSFER PAID quá hạn không bị cancel.

**2. Non-Existent Endpoint Behavior**
Làm rõ `/not-exist` behavior:
- `GET /api/v1/not-exist` không token trả 401 vì Spring Security chặn trước.
- `GET /api/v1/not-exist` có token trả 404 Endpoint not found.
Đây là behavior hợp lý.

## H. Regression Script Improvements
- Script captures real HTTP status codes using `Invoke-WebRequest -UseBasicParsing`.
- Script uses unique `runId` test data to avoid conflicts on subsequent runs.
- Admin credential precondition: `ADMIN_EMAIL`/`ADMIN_PASSWORD` hoặc default `admin@gmail.com`.
- Old token after lock user tested and verifies it returns `401 Unauthorized`.
- Idempotency retry asserts same `orderId` and same `orderCode`.
- Product search/filter/sort tested thoroughly.
- Admin payment status tested (`PATCH /api/v1/admin/orders/{orderId}/payment-status` with `PAID`).
- Scheduler evidence manual/automated (detailed in Section G).
- Final script result: ALL TESTS PASSED.

## I. Final Conclusion
The API is **Code Complete** and ready for GitHub display and inclusion in the CV. All defined MVP features function flawlessly and robustly with standardized error handling and strict security measures.
