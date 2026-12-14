# ADR-0004: Hexagonal architecture inside each service

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

Each service talks to several technologies: REST, PostgreSQL, Camunda job workers, Kafka. If
business rules are mixed with framework code, they are hard to test and every technology change
touches the domain.

## Decision

Structure each service as **ports and adapters** (hexagonal architecture), combined with
**Domain-Driven Design** building blocks:

```
<service base package>
├── domain        aggregates, value objects, domain events (plain Java)
├── application   use cases (inbound ports) and the outbound ports they need
├── adapter
│   ├── in        REST controllers, gRPC services, Camunda job workers, Kafka consumers
│   └── out       JPA repositories, outbox, gRPC clients of other services
└── config        Spring configuration
```

Dependencies point inwards only: `adapter -> application -> domain`. The rules are executable:
the shared `libs/architecture-rules` module contains ArchUnit rules that every service checks in its
test suite.

## Consequences

- Business rules can be unit-tested without Spring, a database or Camunda.
- A Camunda job worker and a REST controller can call the same use case.
- More types (ports, mappers) than a layered CRUD service; the benefit grows with the complexity of
  the domain.

## Alternatives considered

- **Classic layered architecture** (controller, service, repository): fewer types, but the domain
  usually ends up depending on JPA entities.
- **Package by feature only:** good cohesion, but does not prevent framework leakage into the domain.
