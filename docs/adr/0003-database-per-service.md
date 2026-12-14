# ADR-0003: Database per service with PostgreSQL and Flyway

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

Services must be deployable and changeable independently. A shared database lets services read and
write each other's tables, which creates hidden coupling and makes schema changes risky.

## Decision

- Every service owns its data. No service reads another service's tables; data is exchanged through
  APIs, job variables or events.
- PostgreSQL 18 is used for all services. Locally, **one PostgreSQL server** hosts a **separate
  database and login role per service** (`order_db` / `order_service`, ...). Roles cannot access other
  databases. In production each database could live on its own server without code changes.
- Schemas are versioned with **Flyway** migrations in `src/main/resources/db/migration` of each
  service. Hibernate only validates the schema (`ddl-auto: validate`).
- The server runs with `wal_level=logical` so that Debezium can capture changes (phase 5).

## Consequences

- Queries that span services need API composition or read models (CQRS) instead of joins.
- Consistency across services is eventual and is handled by the saga (ADR-0002).
- Running a single server keeps the local footprint small while preserving logical isolation.

## Alternatives considered

- **Shared database:** simple joins, but strong coupling; rejected.
- **One PostgreSQL container per service:** stronger isolation, more memory and more ports to
  manage locally; not needed to demonstrate the pattern.
- **Schema per service in one database:** weaker isolation than separate databases.
- **Liquibase:** equivalent capabilities; Flyway's plain SQL migrations are easier to read.
