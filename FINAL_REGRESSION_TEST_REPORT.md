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

## F. Remaining Limitations
1.  **Payment Gateway**: Not integrated. Payment processing is simulated manually (status changes).
2.  **Token Blacklisting**: Logout API does not currently invalidate the JWT on the server side (Stateful blacklisting using Redis). Handled client-side only.
3.  **Scheduler Distributed Lock**: The Order Timeout Scheduler works perfectly for a single instance, but lacks ShedLock/Redis distributed locking for multi-instance deployments. (Verified manually via SQL: `UPDATE orders SET created_at = DATE_SUB(NOW(), INTERVAL 31 MINUTE) WHERE id = ...`, after which the scheduler successfully transitioned BANK_TRANSFER UNPAID PENDING order to CANCELLED status with reason PAYMENT_TIMEOUT, and accurately ignored equivalent COD orders).
4.  **Idempotency Concurrency**: Basic idempotency key storage works, but concurrent multi-thread stress testing under high load has not been aggressively verified.

## G. Final Conclusion
The API is **Code Complete** and ready for GitHub display and inclusion in the CV. All defined MVP features function flawlessly and robustly with standardized error handling and strict security measures.


*   **Accurate HTTP Statuses**: Script now uses `Invoke-WebRequest -UseBasicParsing` and extracts correct status codes via robust error handling catch blocks (accurately distinguishes 200, 201, 400, 401, 403, 404, 409, 500).
*   **Test Data Reusability**: Uses a timestamp suffix (`$runId`) for user emails, category names, product names, SKUs, and Idempotency keys, ensuring the script is inherently re-runnable without manual DB cleanup.
*   **Admin Credentials Precondition**: Supports `$env:ADMIN_EMAIL` and `$env:ADMIN_PASSWORD` (defaults to `admin@gmail.com`). Validates existence gracefully before continuing tests.
*   **Security Lock Mechanisms Verified**: Old tokens are rigorously verified to return `401 Unauthorized` after the user is administratively locked. Tested the `/not-exist` route to confirm it correctly returns `401 Unauthorized` when accessed without a token (due to SecurityFilterChain blocking it first) and `404 Not Found` when accessed with a valid token.
*   **Rigorous Idempotency Asserts**: Retry execution asserts the exact `orderId` and `orderCode` mapping back to the first created instance, and queries public product APIs before and after execution to mathematically verify that the item stock was not deducted twice.
*   **Product Search/Filter/Sort**: Added robust regressions searching by `$runId` keyword, verifying categorization, and asserting exact bounds of queries.
*   **Final Status**: ALL TESTS PASSED!


*   **Accurate HTTP Statuses**: Script now uses Invoke-WebRequest -UseBasicParsing and extracts correct status codes via robust error handling catch blocks (accurately distinguishes 200, 201, 400, 401, 403, 404, 409, 500).
*   **Test Data Reusability**: Uses a timestamp suffix ($runId) for user emails, category names, product names, SKUs, and Idempotency keys, ensuring the script is inherently re-runnable without manual DB cleanup.
*   **Admin Credentials**: Falls back to dmin@gmail.com/Password@123 but supports $env:ADMIN_EMAIL and $env:ADMIN_PASSWORD. Validates existence gracefully before continuing tests.
*   **Rigorous Verification**: Introduced structured assertions (Assert-Equals, Assert-NotNull) that capture and total failures at the end of execution. Added Idempotency checks asserting exact orderId retention and correctly matching the itemId mapping for Cart items.
*   **Lock Mechanism Verification**: Demonstrated that reusing a pre-existing token moments after a user gets locked correctly returns a 401 Unauthorized.
*   **Final Status**: All updated assertions PASS on the latest code build.

## H. Regression Script Improvements
*   **Accurate HTTP Statuses**: Script now uses Invoke-WebRequest -UseBasicParsing and extracts correct status codes via robust error handling catch blocks (accurately distinguishes 200, 201, 400, 401, 403, 404, 409, 500).
*   **Test Data Reusability**: Uses a timestamp suffix ($runId) for user emails, category names, product names, SKUs, and Idempotency keys, ensuring the script is inherently re-runnable without manual DB cleanup.
*   **Admin Credentials Precondition**: Supports $env:ADMIN_EMAIL and $env:ADMIN_PASSWORD (defaults to dmin@gmail.com). Validates existence gracefully before continuing tests.
*   **Security Lock Mechanisms Verified**: Old tokens are rigorously verified to return 401 Unauthorized after the user is administratively locked. Tested the /not-exist route to confirm it correctly returns 401 Unauthorized when accessed without a token (due to SecurityFilterChain blocking it first) and 404 Not Found when accessed with a valid token.
*   **Rigorous Idempotency Asserts**: Retry execution asserts the exact orderId and orderCode mapping back to the first created instance, and queries public product APIs before and after execution to mathematically verify that the item stock was not deducted twice.
*   **Product Search/Filter/Sort**: Added robust regressions searching by $runId keyword, verifying categorization, and asserting exact bounds of queries.
*   **Final Status**: ALL TESTS PASSED!
