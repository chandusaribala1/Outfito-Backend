# Outfito backend

Spring Boot 3.5.6 REST API for the Angular storefront. PostgreSQL stores product inventory, customer accounts, shopping bags, wishlists and orders.

## Prerequisites and database setup

- JDK 21
- PostgreSQL
- DBeaver (for running the SQL scripts)

The backend connects to database `tm`, schema `os`, as user `postgres` by default. The schema and its base tables must already exist. Scripts `00`–`05` bootstrap the separate `outfito` demo database; `03_reset_dev_only.sql` is destructive and must not be run against application data. Scripts `06` and `07` are additive upgrades for the configured application schema.

## Environment variables

Set these in IntelliJ's Run Configuration under **Environment variables**. The database password has no default and must be supplied through the environment or `application-local.properties`.

| Variable                     | Purpose                                                                        |
| ---------------------------- | ------------------------------------------------------------------------------ |
| `DB_URL`                     | JDBC URL; defaults to `jdbc:postgresql://localhost:5432/tm`                    |
| `DB_USERNAME`                | PostgreSQL username; defaults to `postgres`                                    |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL password                                                            |
| `ADMIN_EMAIL`                | Optional first admin email                                                     |
| `ADMIN_PASSWORD`             | Optional first admin password                                                  |
| `CORS_ALLOWED_ORIGINS`       | Optional comma-separated frontend origins; defaults to `http://localhost:4200` |

`.env.example` lists these names without credentials. Do not commit local secrets. To create the first administrator, set `ADMIN_EMAIL` and `ADMIN_PASSWORD`; on startup the app creates that account if the email is not already present. Passwords are stored as BCrypt hashes. Login uses a server session cookie; the frontend keeps returned user details in memory and sends the cookie with API calls.

## Run and verify

From this folder, run:

```bash
./mvnw spring-boot:run
./mvnw test
```

On Windows, use `mvnw.cmd spring-boot:run` and `mvnw.cmd test`. Tests use mocks and HTTP stubs; they do not need a database or public network access. Swagger UI is at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).

Run the backend first, then open the frontend folder (the parent folder containing `package.json`) and run `npm start`. Browse at `http://localhost:4200`. The Angular app calls `http://localhost:8080/api`.

## API endpoints

| Method                           | Path                                                 | Access                            |
| -------------------------------- | ---------------------------------------------------- | --------------------------------- |
| `POST`                           | `/api/auth/register`, `/api/auth/login`              | Public                            |
| `GET`                            | `/api/auth/me`                                       | Signed in with the session cookie |
| `GET`                            | `/api/products`, `/api/products/{id}`                | Public                            |
| `POST`, `PUT`, `DELETE`          | `/api/admin/products` and `/api/admin/products/{id}` | Admin                             |
| `GET`, `POST`, `PATCH`, `DELETE` | `/api/cart` and `/api/cart/{id}`                     | Signed in with the session cookie |
| `GET`, `POST`, `DELETE`          | `/api/wishlist` and `/api/wishlist/{productId}`      | Signed in with the session cookie |
| `POST`, `GET`                    | `/api/orders`, `/api/orders/{id}`                    | Signed in with the session cookie |
| `PUT`                            | `/api/orders/{id}/cancel`                            | Order owner                       |
| `POST`                           | `/api/orders/{orderId}/items/{itemId}/return`         | Order owner; delivered within 7 days |
| `POST`                           | `/api/orders/{orderId}/items/{itemId}/replacement`    | Order owner; delivered within 7 days |
| `POST`                           | `/api/products/{productId}/stock-notifications`       | Customer                          |
| `GET`, `PATCH`                   | `/api/stock-notifications`, `/api/stock-notifications/{id}/read` | Customer             |
| `PUT`                            | `/api/admin/orders/{id}/status`                      | Admin                             |
| `GET`                            | `/api/admin/orders?page=0&size=10`, `/api/admin/products` | Admin                         |
| `GET`                            | `/api/pincode/{pin}`                                 | Public                            |

Vendor API routes require the `VENDOR` role (and approved vendor status). `GET /api/vendor/orders?page=0&size=10` returns a Spring Data page, including each item's current shared product stock; tracking and expected delivery date updates are scoped to order items owned by the authenticated vendor. Product responses include `deliveryDays`; the vendor form accepts 1–60 days. Checkout snapshots an estimated date per order item, while marking an item delivered records its actual date.

For the existing application database, apply `database/06_delivery_and_order_pages.sql` and then `database/07_stock_notifications_and_returns.sql` once. Both scripts set the search path to `os`, preserve existing rows, and add/backfill only the new delivery, notification and order-item link fields. The backend uses `spring.jpa.hibernate.ddl-auto=validate`; startup validates the schema but does not run migrations automatically. The configured `tm.os` database in this workspace has both migrations applied and was verified by starting the backend successfully on an ephemeral port. The backend still uses the existing mock payment integration.

## Where each topic is used

| Class or file                                                  | Topic used                                                                                  |
| -------------------------------------------------------------- | ------------------------------------------------------------------------------------------- |
| Controllers, `GlobalExceptionHandler`, `OpenApiConfig`         | REST methods, request validation, status codes, DTO responses, Swagger                      |
| `ProductService`                                               | Stream filters, `Predicate`, `Comparator`, method references and DTO mapping                |
| `CartService`, `OrderService`                                  | BigDecimal totals, transactional checkout, deterministic pessimistic row locks for stock and cancellation |
| `AuthService`, repositories, `PincodeClient`, `ProductService` | `Optional` lookups and optional update fields                                               |
| Entities and `OrderService`                                    | `Instant` timestamps                                                                        |
| DTO records and `AppProperties`                                | Java 17 records                                                                             |
| `OrderService`, `PaymentResult`                                | Java 21 sealed types, pattern matching switch, switch expressions and sequenced collections |
| `HttpClientConfig`, `PincodeClient`                            | `RestTemplate` timeout and India Post lookup                                                |
| `HttpClientConfig`, `PaymentClient`                            | `WebClient` timeout and one blocking call at the synchronous payment boundary               |
| `SecurityConfig`, `AuthService`, `CustomUserDetailsService`    | Session login, BCrypt password checks and authorization                                     |
| `OrderRepository`, `VendorService`, `AdminService`             | Spring Data `Pageable`/`Page`, vendor scoping and platform-wide admin order pagination      |
| `StockNotificationService`, `StockNotification`                | Deduplicated restock subscriptions and a persisted customer notification inbox             |
| `OrderService`, return/replacement repositories                | Seven-day delivery eligibility and item-scoped request records                             |
| `src/test/java`                                                | JUnit 5, Mockito, AssertJ, MVC slice tests and stubbed HTTP clients                         |
| `pom.xml`                                                      | Java 21 and `project.build.sourceEncoding=UTF-8`                                            |

Java 18 made UTF-8 the default charset. The project also sets the source encoding explicitly so builds remain clear and portable.
