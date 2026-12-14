# ADR-0005: Maven multi-module monorepo

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

The system has eight deployable services and a few shared libraries. Changes such as a new saga
step usually touch several services at once. Each service must still be buildable and runnable on
its own.

## Decision

- Keep all services in **one repository** (`services/*`, `libs/*`, `infra/*`, `docs/*`).
- Use **Maven** with a root aggregator POM that inherits from `spring-boot-starter-parent` and
  centralizes versions (Spring Cloud, Camunda, springdoc, ArchUnit) and plugins (Enforcer, Spotless,
  Checkstyle, JaCoCo).
- Every service is a self-contained Spring Boot application that can be started from its own
  directory (`cd services/order-service && ../../mvnw spring-boot:run`).
- The **Maven Wrapper** pins the Maven version; the Enforcer plugin requires JDK 25.
- Shared code is kept to technical libraries (for example architecture rules). Domain code is not
  shared between services.

## Consequences

- One pull request can change a contract and all its consumers atomically.
- One CI pipeline and one set of quality rules for all services.
- Versions of services are coupled in the repository; independent release cadences would need
  per-module versioning later.

## Alternatives considered

- **Repository per service:** maximum independence, but cross-service changes need coordinated pull
  requests; too much overhead for a reference project.
- **Gradle:** comparable features; Maven was chosen for its declarative model and wide adoption.
