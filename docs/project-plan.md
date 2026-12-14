# Project Plan

## 1. Goal

Build a realistic e-commerce checkout on a **microservice architecture** and show, step by step,
how **data consistency** is achieved without distributed (2PC) transactions. The core technique is
the **Saga pattern (orchestration)** running on **Camunda 8**, surrounded by the patterns and tools
that a production-grade system needs: transactional outbox, CDC, idempotent consumers, resilience,
observability, security and automated testing at every level.

The repository is also a learning resource: every phase ships with a guide that explains **what**
was built and **why** (see `docs/phases`).

## 2. Technology baseline

| Area | Choice | Version (Dec 2026) |
|---|---|---|
| Language | Java (LTS) | 25 |
| Framework | Spring Boot | 4.2.x |
| Cloud | Spring Cloud (Gateway) | 2026.0.x |
| Workflow / Saga orchestrator | Camunda 8 self-managed (Zeebe, Operate, Tasklist) | 8.10.x |
| Database | PostgreSQL, one database per service | 18 |
| Schema migrations | Flyway | managed by Spring Boot |
| Internal RPC | gRPC + Protocol Buffers (Spring Boot gRPC), buf | grpc-java 1.84 |
| Messaging | Apache Kafka (KRaft, no ZooKeeper) | 4.4 |
| Change data capture | Debezium (Kafka Connect) | Phase 5 |
| Identity | Keycloak (OAuth2 / OIDC, JWT) | Phase 6 |
| Observability | OpenTelemetry, Prometheus, Grafana, Tempo, Loki | Phase 7 |
| Build | Maven multi-module + Maven Wrapper | 3.9.x |
| Local runtime | Docker Compose | v2 |

## 3. Services

| Service | Responsibility | Port |
|---|---|---|
| `api-gateway` | Single entry point, routing, token relay, rate limiting | 8000 |
| `order-service` | Order aggregate, starts and owns the checkout saga (BPMN) | 8081 |
| `inventory-service` | Stock reservation / release | 8082 |
| `payment-service` | Payment authorization / refund | 8083 |
| `shipping-service` | Shipment scheduling / cancellation | 8084 |
| `notification-service` | Customer notifications, reacts to domain events (choreography) | 8085 |
| `customer-service` | Customer profile, addresses, credit limit | 8087 (gRPC 9087) |
| `catalog-service` | Products and prices | 8088 (gRPC 9088) |

Infrastructure ports: Camunda REST and web apps `8080`, Zeebe gRPC `26500`, Camunda management
`9600`, PostgreSQL `5432`, Kafka `9092`, Kafka UI `8090`.

## 4. The checkout saga (target state)

```mermaid
flowchart LR
    A([Order placed]) --> B[Validate customer]
    B --> C[Reserve stock]
    C --> D[Authorize payment]
    D --> E[Schedule shipment]
    E --> F([Order confirmed])
    D -. payment failed .-> X1[Release stock]
    E -. shipping failed .-> X2[Refund payment] --> X1
    X1 --> Z([Order cancelled])
```

Each forward step has a **compensating action**. Camunda keeps the saga state durable, retries
failed jobs, handles timeouts and makes every running and completed instance visible in Operate.

## 5. Concepts covered

| Concept | Why it matters | Phase |
|---|---|---|
| Saga (orchestration) with BPMN | Consistency across services without 2PC | 3, 4 |
| Compensating transactions | Semantic undo of completed steps | 4 |
| Database per service + Flyway | Loose coupling, independent schema evolution | 1, 2 |
| Hexagonal architecture + DDD | Business logic isolated from frameworks | 2 |
| Transactional outbox + Debezium CDC | Atomic "write to DB and publish an event" | 5 |
| Idempotent consumer / inbox | Safe handling of at-least-once delivery | 5 |
| Kafka and choreography | Compare event-driven choreography with orchestration | 5 |
| Resilience4j | Retry, circuit breaker, timeout, bulkhead | 4 |
| API Gateway | Single entry point, cross-cutting concerns | 6 |
| gRPC + Protocol Buffers | Typed, versioned internal contracts; REST stays at the edge | 1, 2 |
| buf (lint, breaking-change detection) | Contract compatibility checked in CI | 1, 8 |
| Keycloak (OAuth2/JWT) | Authentication and authorization between services | 6 |
| OpenTelemetry + Grafana stack | Distributed tracing, metrics, logs | 7 |
| Testcontainers + Camunda Process Test | Real infrastructure in tests, saga tests | 1, 3, 8 |
| Contract testing (Spring Cloud Contract) | Safe API evolution between services | 8 |
| ArchUnit | Architecture rules as executable tests | 1, 2 |

## 6. Phases

Every phase is delivered as **one pull request** that contains **several focused commits** following
[Conventional Commits](https://www.conventionalcommits.org/). Reading `git log` shows which part of
which phase each commit delivered. Each phase also adds a learning guide under `docs/phases`.


### Phase 1: Foundation
- Maven multi-module monorepo, Maven Wrapper, Java 25 enforced
- Skeleton of all eight services with a hexagonal package layout, Actuator and Flyway
- Code quality gates: Spotless, Checkstyle, JaCoCo, Maven Enforcer, ArchUnit
- Docker Compose: Camunda 8, PostgreSQL (database per service), Kafka, Kafka UI
- GitHub Actions CI, PR title lint, Dependabot, issue and PR templates
- Repository standards: README, CONTRIBUTING, CODE_OF_CONDUCT, SECURITY, CHANGELOG, ADRs, C4 diagrams

### Phase 2: Domain model and APIs
- DDD aggregates per service (Order, StockItem, Payment, Shipment, Customer, Product)
- REST APIs documented with OpenAPI (springdoc) for clients
- gRPC query APIs (`CatalogService`, `CustomerService`) implemented; `order-service` calls them with
  deadlines and maps gRPC status codes to domain errors
- Flyway migrations for the domain tables, persistence adapters
- Global error handling with RFC 9457 Problem Details

### Phase 3: Checkout saga, happy path
- `checkout` BPMN process, deployed by `order-service`
- Job workers in each participating service
- Order status driven by the process; inspection in Operate
- Camunda Process Test for the happy path

### Phase 4: Compensation and failure handling
- Compensation flow (BPMN compensation / error events)
- Business errors vs. technical errors, retries and incidents
- Timeouts (timer boundary events), Resilience4j around outbound calls
- Process tests for every failure scenario

### Phase 5: Transactional outbox, CDC and Kafka
- Outbox table in each service, Debezium Postgres connector (Outbox Event Router)
- Inbox table and idempotent consumers
- `notification-service` reacts to domain events (choreography), side by side with the orchestrated saga

### Phase 6: Edge and security
- Spring Cloud Gateway routes, rate limiting
- Keycloak realm, OAuth2 resource servers, token relay, service-to-service client credentials

### Phase 7: Observability
- OpenTelemetry (traces, metrics, logs) through an OTel Collector
- Prometheus, Grafana, Tempo, Loki; dashboards for the saga
- Correlating a process instance with traces

### Phase 8: Test strategy and quality
- Spring Cloud Contract for REST APIs, buf breaking-change detection for gRPC contracts
- End-to-end saga test with Testcontainers
- SonarCloud analysis and coverage reporting, CodeQL

### Phase 9: Release
- Container images (Spring Boot buildpacks / Jib), full-stack compose profile
- Release automation and `v1.0.0`

## 7. Working agreement

- `main` is protected; work happens on feature branches and is merged by pull request.
- Commit messages and PR titles follow Conventional Commits.
- Everything visible on GitHub (code, commits, PRs, issues, documentation) is in English.
- Architecture decisions are recorded as ADRs in `docs/adr`.
