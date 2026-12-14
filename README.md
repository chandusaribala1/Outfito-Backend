# Outfito backend

Spring Boot 3.5.6 REST API for the Angular storefront. PostgreSQL stores product inventory, customer accounts, shopping bags, wishlists and orders.

## Prerequisites and database setup

- JDK 21
- PostgreSQL
- DBeaver (for running the SQL scripts)

The backend connects to database `tm`, schema `os`, as user `postgres` by default. The schema and its tables must already exist. The SQL scripts in `database/` are for the separate `outfito` demo setup; do not use them to reset or change the `tm.os` database.

## Environment variables

Set these in IntelliJ's Run Configuration under **Environment variables**. The database password has no default and must be supplied through the environment or `application-local.properties`.

| Variable                     | Purpose                                                                        |
| ---------------------------- | ------------------------------------------------------------------------------ |
| `DB_URL`                     | JDBC URL; defaults to `jdbc:postgresql://localhost:5432/outfito`               |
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
| `PUT`                            | `/api/admin/orders/{id}/status`                      | Admin                             |
| `GET`                            | `/api/pincode/{pin}`                                 | Public                            |

## Where each topic is used

| Class or file                                                  | Topic used                                                                                  |
| -------------------------------------------------------------- | ------------------------------------------------------------------------------------------- |
| Controllers, `GlobalExceptionHandler`, `OpenApiConfig`         | REST methods, request validation, status codes, DTO responses, Swagger                      |
| `ProductService`                                               | Stream filters, `Predicate`, `Comparator`, method references and DTO mapping                |
| `CartService`, `OrderService`                                  | BigDecimal subtotal reduction and transactions                                              |
| `AuthService`, repositories, `PincodeClient`, `ProductService` | `Optional` lookups and optional update fields                                               |
| Entities and `OrderService`                                    | `Instant` timestamps                                                                        |
| DTO records and `AppProperties`                                | Java 17 records                                                                             |
| `OrderService`, `PaymentResult`                                | Java 21 sealed types, pattern matching switch, switch expressions and sequenced collections |
| `HttpClientConfig`, `PincodeClient`                            | `RestTemplate` timeout and India Post lookup                                                |
| `HttpClientConfig`, `PaymentClient`                            | `WebClient` timeout and one blocking call at the synchronous payment boundary               |
| `SecurityConfig`, `AuthService`, `CustomUserDetailsService`    | Session login, BCrypt password checks and authorization                                     |
| `src/test/java`                                                | JUnit 5, Mockito, AssertJ, MVC slice tests and stubbed HTTP clients                         |
| `pom.xml`                                                      | Java 21 and `project.build.sourceEncoding=UTF-8`                                            |

Java 18 made UTF-8 the default charset. The project also sets the source encoding explicitly so builds remain clear and portable.
