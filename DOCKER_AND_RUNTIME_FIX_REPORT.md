# Docker and Local Runtime Configuration Fix Report

## A. Root Causes

* **Docker Port Conflict:** The error `ports are not available: exposing port TCP 0.0.0.0:3306` occurred because the local Windows MySQL service was already occupying port `3306`. Docker failed to bind host port `3306` to the MySQL container.
* **Access Denied Error:** Local `mvn spring-boot:run` execution threw `Access denied for user 'root'@'localhost'` because PowerShell does not automatically parse `.env` files. Without environmental variables, Spring Boot fell back to the default `change_me` password, which naturally did not match the local MySQL instance's password.
* **Stale Docker Volume:** The Docker container volume `mysql_data` had previously been initialized with a different root password. Even when the `docker-compose.yml` was updated, the database engine retained the old password on the existing persistent volume.

## B. Files Changed

* `docker-compose.yml`:
  * Altered exposed MySQL port to map host port `3307` to container port `3306`.
  * Configured `SPRING_DATASOURCE_URL` for the app container to connect strictly via the Docker-internal `mysql:3306` hostname instead of `localhost`.
  * Included scheduler environment variables.
* `src/main/resources/application-docker.yml`:
  * Incorporated missing default properties for `app.order.payment-timeout-minutes` and `payment-timeout-scheduler-fixed-rate-ms`.
* `.env.example`:
  * Scrubbed real credentials, replacing them strictly with generic placeholders (e.g., `change_me`).
  * Removed ambiguous variables that could pollute the Docker container (like setting `SPRING_DATASOURCE_URL` to `localhost`).
* `README.md`:
  * Completely restructured the "How to Run" section, documenting three explicit runtime modes.
* `docs/scripts/run-local.example.ps1`:
  * Created an example script demonstrating how to properly inject environmental variables via PowerShell before running `mvn spring-boot:run`.
* `Dockerfile`:
  * Changed the image tag from an unresolvable `maven:3.9.9-eclipse-temurin-17-jammy` to `maven:3.9-eclipse-temurin-17`.

## C. Final Runtime Modes

The application now supports three unambiguous runtime modes as documented in the `README.md`:

* **Mode A:** Local Spring Boot App + Local MySQL (Port `3306`).
* **Mode B:** Local Spring Boot App + Docker MySQL (Port `3307`).
* **Mode C:** Full Docker App (`ecommerce_app`) + Docker MySQL (`ecommerce_mysql:3306`).

## D. Verification Result

* `docker compose config`: Validated correctly. MySQL publishes `3307` and targets `3306`.
* `docker compose up -d mysql`: Container started cleanly (`healthy`).
* `docker ps`: Confirmed MySQL is operating on `0.0.0.0:3307->3306/tcp`.
* `mvn spring-boot:run`: Successfully started in Mode B connecting to Docker MySQL `localhost:3307` using `change_me` credentials.
* **Health Check**: Endpoint `/api/v1/health` responded with `StatusCode 200` (`{"status":"UP"}`).
* `mvn test`: Executed utilizing the in-memory H2 database; `BUILD SUCCESS`, 31 tests passed, 0 failures.
* `regression_test.ps1`: Regression script executed gracefully over `http://localhost:8080`; `ALL TESTS PASSED`.

## E. Remaining Notes

* Real credentials (`.env`) are correctly isolated from version control.
* `.env.example` safely uses placeholders.
* If encountering future authentication issues via Docker MySQL, remember that the persistent volume cache survives container restarts. Perform a `docker compose down -v` to thoroughly wipe the volume and recreate the DB instance with updated credentials.
