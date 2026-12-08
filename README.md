# POS System — Phase 01

Production-oriented Spring Boot modular monolith foundation for a multi-tenant POS system.

## Stack

Java 21, Spring Boot 3.5.8, Spring Web/Security/Data JPA, PostgreSQL, Flyway, Redis, Actuator, Springdoc OpenAPI, JUnit 5, Mockito, and Testcontainers.

## Local setup

1. Install Java 21 and Docker.
2. Copy `.env.example` to `.env` and replace development credentials if required.
3. Start dependencies: `docker compose up -d postgres redis`.
4. Export the variables before running outside Compose: `set -a; source .env; set +a`.
5. Run: `./mvnw spring-boot:run`.
6. Check `GET http://localhost:8080/api/v1/health`, `GET /api/v1/version`, and `GET /swagger-ui.html`.

The default development database is `pos`, with username `pos` and password `change-me` when started through Compose. If using an existing local PostgreSQL instead of Compose, create the matching role and database first:

```sql
CREATE ROLE pos LOGIN PASSWORD 'change-me';
CREATE DATABASE pos OWNER pos;
```

Alternatively, point `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` at an existing PostgreSQL role. A startup error such as `FATAL: role "pos" does not exist` means PostgreSQL was reachable but the configured role has not been created; Flyway cannot run until credentials are valid.

Run verification with `./mvnw clean verify`. The default schema policy is Flyway migrations plus `hibernate.ddl-auto=validate`; production secrets must be supplied through environment variables or a secret manager.

## Architecture

The code uses a package-by-feature modular monolith boundary for authentication, users, businesses, branches, products, inventory, sales, payments, reports, and accounting. Only platform endpoints are exposed in Phase 01. Future business endpoints must require authentication and resolve a tenant through `TenantContext`; entities must carry tenant ownership and repositories must enforce it.

All IDs are UUIDs, timestamps are UTC `Instant`, monetary values must be `BigDecimal`/PostgreSQL `NUMERIC`, responses use `ApiResponse`/`PageResponse`, and errors use RFC 9457 `ProblemDetail`. Request IDs are returned in `X-Request-Id` and included in JSON console logs.

## Profiles and endpoints

- `dev` (default): local PostgreSQL/Redis defaults and development OpenAPI.
- `test`: isolated H2 context profile for fast unit/context tests.
- `prod`: hardened schema and health-detail settings; use external configuration.
- `GET /api/v1/health`: minimal public status.
- `GET /api/v1/version`: public application version.
- `GET /actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`: operational health.
- `/swagger-ui.html` and `/v3/api-docs`: enabled for development.

## Security notes

CSRF is disabled because the API is stateless; all non-public endpoints require authentication. CORS is allowlisted by `CORS_ALLOWED_ORIGINS`. No real secrets are committed. Error responses do not expose exception messages or stack traces. Tenant CRUD is deliberately not exposed until authentication and authorization are implemented.

## Phase 01 limitations

Authentication, user management, tenant-aware business workflows, transaction-specific stock/payment logic, Redis caching, and production identity-provider integration are prepared as boundaries but are not claimed as implemented.
