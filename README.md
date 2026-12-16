# Outfito — Backend

A Java and Spring Boot REST API for the Outfito e-commerce application. The backend manages customer accounts, vendor catalogues, inventory, shopping bags, wishlists, orders and fulfilment using PostgreSQL.

[Frontend repository](https://github.com/chandusaribala1/Outfito-frontend) · [Getting started](#getting-started) · [API reference](#api-reference)

## Features

- Session-based authentication with BCrypt password hashing and role-based authorization (ADMIN, VENDOR, CUSTOMER).
- Product catalogue, vendor-scoped management and inventory validation.
- Shopping bag, wishlist, server-calculated totals and transactional checkout.
- Mock payment integration, order cancellation and item-level fulfilment tracking.
- Estimated delivery dates and actual delivery dates; return and replacement requests within seven days of delivery.
- Restock subscriptions, customer notification inbox and paginated order management.
- Sales reporting, pincode lookup, request validation and centralized exception handling.

## Technology stack

| Technology | Purpose |
| --- | --- |
| Java 21 | Application language |
| Spring Boot 3.5.6 / Spring MVC | REST application framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA / Hibernate | Persistence and transactions |
| PostgreSQL | Relational database |
| Maven Wrapper | Build and dependency management |
| WebClient / RestTemplate | Payment and pincode integrations |
| Swagger / OpenAPI | API documentation |
| JUnit 5, Mockito, AssertJ | Testing |

## Architecture

```mermaid
flowchart TD
    A[Angular frontend] --> B[Spring Security filter chain]
    B --> C[REST controllers]
    C --> D[Business services]
    D --> E[Spring Data repositories]
    E --> F[(PostgreSQL)]
    D --> G[Mock payment integration]
    D --> H[Pincode integration]
    D --> I[Product image storage]
```

Controllers handle HTTP requests and DTOs; services enforce business rules; repositories encapsulate persistence. Database transactions and pessimistic locking protect inventory during checkout and cancellation.

## Getting started

### Prerequisites

- JDK 21
- PostgreSQL
- Git
- DBeaver or psql for database setup

### Clone

```bash
git clone https://github.com/chandusaribala1/Outfito-Backend.git
cd Outfito-Backend
```

### Database setup

The existing application configuration targets database `tm`, schema `os`. Its base tables must exist before startup. Hibernate uses schema validation, not automatic schema creation.


### Environment configuration

Set the following variables in your shell or IntelliJ run configuration. Consult `.env.example` for the configuration template.

| Variable | Value / purpose |
| --- | --- |
| `DB_URL` | Default: `jdbc:postgresql://localhost:5432/tm` |
| `DB_USERNAME` | Default: `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Required database password |
| `ADMIN_EMAIL` | Optional initial administrator email |
| `ADMIN_PASSWORD` | Optional initial administrator password |
| `CORS_ALLOWED_ORIGINS` | Default: `http://localhost:4200` |

When initial administrator credentials are configured, startup can create the account if absent. Never commit passwords or local secret files.

### Run

Windows:

```bat
mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

| Service | URL |
| --- | --- |
| Backend | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Angular frontend | http://localhost:4200 |

## Project structure

```text
Outfito-Backend/
├── database/              # SQL setup and migration scripts
├── src/main/java/com/outfito/backend/
│   ├── controller/        # REST endpoints
│   ├── service/           # Business logic
│   ├── repository/        # Database access
│   ├── entity/            # JPA domain entities
│   └── ...                # DTOs, security and configuration
├── src/main/resources/    # Application configuration
├── src/test/java/         # Automated tests
├── pom.xml
└── README.md
```

## API reference

Selected endpoints are listed below. Swagger UI provides the detailed request and response contracts.

| Method | Endpoint | Access |
| --- | --- | --- |
| POST | `/api/auth/register`, `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated |
| GET | `/api/products`, `/api/products/{id}` | Public |
| GET | `/api/pincode/{pin}` | Public |
| GET, POST | `/api/cart`, `/api/wishlist` | Authenticated |
| POST | `/api/orders` | Authenticated |
| GET | `/api/orders/{id}` | Order owner |
| PUT | `/api/orders/{id}/cancel` | Order owner |
| POST | `/api/orders/{orderId}/items/{itemId}/return` | Eligible order owner |
| POST | `/api/orders/{orderId}/items/{itemId}/replacement` | Eligible order owner |
| POST | `/api/products/{productId}/stock-notifications` | Customer |
| GET | `/api/stock-notifications` | Customer |
| GET | `/api/vendor/orders?page=0&size=10` | Approved vendor |
| GET | `/api/admin/orders?page=0&size=10` | Admin |
| PUT | `/api/admin/orders/{id}/status` | Admin |

## Core business workflows

### Checkout and inventory

```mermaid
flowchart TD
    A[Checkout request] --> B[Validate customer and bag]
    B --> C[Lock and validate stock]
    C --> D[Calculate totals on server]
    D --> E[Mock payment workflow]
    E --> F[Persist order and update inventory]
    F --> G[Clear bag and return order response]
```

The service layer coordinates checkout within transactional boundaries. Vendor order queries are scoped to the authenticated vendor; admin queries provide platform-wide access.

### Delivery and after-sales

Product delivery durations range from 1 to 60 days. Checkout records an estimated delivery date for each item. Vendors update fulfilment information for their own items. Delivery completion records the actual date, which is used to determine seven-day return or replacement eligibility.

### Image storage

Product metadata and image references belong in PostgreSQL. Uploaded image files should be persisted in the configured backend storage directory and served through the configured image resource mapping. Existing static catalogue assets may also be referenced. Keep storage paths configurable and back up uploaded files separately from database records.

## Security

- Passwords are hashed using BCrypt; plaintext credentials must not be stored in the database.
- Authentication uses a server-side session cookie. Angular sends credentials with relevant API requests.
- Role checks and ownership restrictions are enforced on the backend.
- Before public deployment, review HTTPS, secure cookie settings, CSRF protection, CORS restrictions, upload validation and secret management.
- Payment processing is a mock integration, not a live payment gateway.

## Testing and build

```bash
./mvnw test
./mvnw clean package
```

On Windows, replace `./mvnw` with `mvnw.cmd`. The documented test suite uses mocks and HTTP stubs; running the complete application requires PostgreSQL.

## Roadmap

- Expanded multi-category catalogue and reusable bulk import
- Improved search relevance and catalogue indexing
- Production-ready payment and image storage integrations

## Author

Chandana Saribali — [GitHub](https://github.com/chandusaribala1)
