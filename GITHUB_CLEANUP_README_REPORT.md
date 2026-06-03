# GitHub Cleanup & Readiness Report

## A. Files Changed
- `FINAL_REGRESSION_TEST_REPORT.md`: Removed duplicated report sections from the top.
- `.gitignore`: Validated that `*.log` is correctly ignored to prevent unnecessary logging files from entering VCS.
- `README.md`: Updated local setup instructions with specific PowerShell environment variable exports (`SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, etc.) ensuring no "Access denied for user root@localhost" connection issues.
- `CategoryService.java`: Added a whitelist validator for the sorting parameters (`ALLOWED_SORT_FIELDS`) to prevent `500 Internal Server Error` due to invalid properties. Defaults to `createdAt`.
- `ProductRepository.java` & `OrderService.java`: Handled stock-zero behaviors gracefully. Implemented an automatic mark-as `OUT_OF_STOCK` atomic JPA query `markOutOfStockIfZero` which runs directly after checkout stock deductions if stock hits zero.

## B. FINAL_REGRESSION_TEST_REPORT duplicate fixed
The repetitive content from lines 1 to 59 was stripped. The final file now holds only one, single, conclusive copy.

## C. app_log.txt removed
Removed `app_log.txt` via `git rm` to ensure a clean repository space.

## D. README runtime env instructions updated
Environment variable guidelines for the database URL, Username, Password, JWT Secret and Token Expiration explicitly documented in `README.md`.

## E. Category sort whitelist fixed
To keep sorting predictable, `CategoryService` now checks against an explicit list of permissible fields (`id`, `name`, `slug`, `status`, `createdAt`, `updatedAt`).

## F. Product stock-zero behavior handled
Instead of leaving products with 0 stock as `ACTIVE`, the `ProductRepository` was upgraded to include an atomic update that flips the status to `OUT_OF_STOCK` whenever a checkout completely drains a product's stock.

## G. Test Results
- **Unit Tests:** `mvn clean test` ran successfully (31 tests pass).
- **Regression Tests:** `.\docs\scripts\regression_test.ps1` completed successfully running dynamically against the application resulting in `ALL TESTS PASSED!`.

## H. Remaining Limitations
- **Payment Gateway:** Not yet integrated; payment processes simulated manually.
- **Token Blacklisting:** Stateless JWTs are not stored server-side.
- **Scheduler Locking:** Redundant execution could occur in distributed environments without Redis or ShedLock integration.
