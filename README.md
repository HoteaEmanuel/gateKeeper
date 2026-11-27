# GateKeeper

GateKeeper is an API gateway platform. Different organisations register their
services with it, and GateKeeper takes care of managing the traffic in front of
them, collecting analytics, and more.

> Demo project. Not intended for production use.

## How it works

1. An organisation registers its services and defines routes (path pattern,
   target URL, allowed methods, timeouts, rate limits, header rules).
2. Client requests go through the gateway, which applies those routes and
   policies and forwards traffic to the right service.
3. Traffic data is collected for analytics.

## Modules

| Module | Purpose |
|---|---|
| `api-management-service` | Management API: organisations, users, roles, routes and gateway policies. Owns the PostgreSQL schema. |
| `smart-gateway-service` | The gateway itself: routes and controls incoming traffic. |
| `analytics-service` | Analytics on the traffic going through the gateway. |

## Tech stack

- Java 21, Spring Boot 4.2
- PostgreSQL with Flyway migrations
- Spring Security (OAuth2 resource server)
- Kafka
- Maven

## Getting started

**Prerequisites:** Java 21 and a running PostgreSQL with a `gate_keeper`
database.

1. Create `api-management-service/.env` (it is gitignored):
   ```
   DB_USERNAME=your_db_user
   DB_PASSWORD=your_db_password
   ```
2. Check the datasource URL in
   `api-management-service/src/main/resources/application.properties`
   (default: `jdbc:postgresql://localhost:5433/gate_keeper`).
3. Build the gateway module, then start the management service:
   ```bash
   cd smart-gateway-service && ./mvnw install -DskipTests
   cd ../api-management-service && ./mvnw spring-boot:run
   ```

The management service runs on port `8081`. Flyway creates the schema and seeds
the roles and platform accounts on first start.

## Database migrations

Migrations live in
`api-management-service/src/main/resources/db/migration`. Never edit one after
it has been applied. Add a new `V<n>__description.sql` instead.

## Status

Early development. The database schema and the management service foundation
are in place. More to come.
