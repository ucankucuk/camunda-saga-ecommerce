# Camunda Saga E-Commerce

[![CI](https://github.com/ucankucuk/camunda-saga-ecommerce/actions/workflows/ci.yml/badge.svg)](https://github.com/ucankucuk/camunda-saga-ecommerce/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)
![Camunda](https://img.shields.io/badge/Camunda-8.10-FC5D0D)

An e-commerce checkout built as microservices that shows how to keep data **consistent across
services** without distributed transactions. The checkout is an **orchestrated saga** executed by
**Camunda 8**, with compensating transactions for every step, surrounded by the patterns a
production system needs: transactional outbox, change data capture, idempotent consumers,
resilience, observability, security and automated testing.

> **Status:** Phase 1 (foundation) of the [roadmap](docs/project-plan.md) is done. Services are
> scaffolded, the infrastructure runs locally and the internal gRPC contracts are in place; the saga
> arrives in phase 3.

## Architecture

```mermaid
flowchart LR
    client([Client]) --> gw[API Gateway]
    gw --> order[Order]
    order -- gRPC --> customer
    order -- gRPC --> catalog[Catalog]
    order -- starts saga --> zeebe[(Camunda 8 / Zeebe)]
    zeebe -- jobs --> customer[Customer]
    zeebe -- jobs --> inventory[Inventory]
    zeebe -- jobs --> payment[Payment]
    zeebe -- jobs --> shipping[Shipping]
    order & inventory & payment & shipping -. events .-> kafka[(Kafka)]
    kafka -.-> notification[Notification]
```

Clients use REST/JSON through the gateway, services query each other over gRPC, the saga drives
participants through Zeebe jobs, and domain events flow through Kafka ([ADR-0008](docs/adr/0008-communication-styles-rest-grpc-zeebe-kafka.md)).
Each service owns its PostgreSQL database. More detail: [architecture overview](docs/architecture/overview.md)
and [architecture decision records](docs/adr/README.md).

| Service | Responsibility | Port |
|---|---|---|
| [api-gateway](services/api-gateway) | Single entry point and routing | 8000 |
| [order-service](services/order-service) | Orders; owns and starts the checkout saga | 8081 |
| [inventory-service](services/inventory-service) | Stock reservation and release | 8082 |
| [payment-service](services/payment-service) | Payment authorization and refund | 8083 |
| [shipping-service](services/shipping-service) | Shipment scheduling and cancellation | 8084 |
| [notification-service](services/notification-service) | Customer notifications from domain events | 8085 |
| [customer-service](services/customer-service) | Customer profiles and credit limits | 8087, gRPC 9087 |
| [catalog-service](services/catalog-service) | Products and prices | 8088, gRPC 9088 |

## Tech stack

Java 25 · Spring Boot 4.2 · Spring Cloud Gateway · gRPC + Protocol Buffers (buf) ·
Camunda 8.10 (Zeebe, Operate, Tasklist) ·
PostgreSQL 18 · Flyway · Apache Kafka 4.4 (KRaft) · Testcontainers · ArchUnit · Spotless ·
Checkstyle · JaCoCo · GitHub Actions · Docker Compose

Planned in later phases: Debezium, Resilience4j, Keycloak, OpenTelemetry, Prometheus, Grafana,
Tempo, Loki, Spring Cloud Contract, SonarCloud.

## Getting started

Prerequisites: **JDK 25**, **Docker** with Docker Compose v2, and optionally **GNU Make**.

```bash
# 1. Build everything and run all tests (Docker must be running for Testcontainers)
./mvnw verify

# 2. Start Camunda, PostgreSQL, Kafka and Kafka UI
make infra-up

# 3. Run a service from its own directory
cd services/order-service
../../mvnw spring-boot:run
```

| Tool | URL | Credentials |
|---|---|---|
| Camunda Operate | <http://localhost:8080/operate> | demo / demo |
| Camunda Tasklist | <http://localhost:8080/tasklist> | demo / demo |
| Kafka UI | <http://localhost:8090> | |
| Order service API docs | <http://localhost:8081/swagger-ui.html> | |

Run `make help` for all shortcuts.

## Repository layout

```
├── services/              one directory per Spring Boot application
├── libs/                  shared libraries (architecture rules, gRPC contracts)
├── infra/docker-compose/  local infrastructure
├── config/                build tool configuration (Checkstyle)
└── docs/
    ├── vision.md          why this project exists
    ├── project-plan.md    roadmap and phases
    ├── architecture/      C4 diagrams
    ├── adr/               architecture decision records
    └── phases/            what each phase built and why
```

## Roadmap

| Phase | Topic | Status |
|---|---|---|
| 1 | Foundation: build, services, infrastructure, CI, standards, gRPC contracts | Done |
| 2 | Domain model and REST APIs | Planned |
| 3 | Checkout saga, happy path | Planned |
| 4 | Compensation, failure handling, resilience | Planned |
| 5 | Transactional outbox, CDC with Debezium, Kafka, idempotent consumers | Planned |
| 6 | API gateway and security with Keycloak | Planned |
| 7 | Observability with OpenTelemetry and Grafana | Planned |
| 8 | Contract tests, end-to-end tests, code quality reporting | Planned |
| 9 | Container images and release | Planned |

Each phase has a learning guide in [docs/phases](docs/phases).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Commits and pull request titles follow
[Conventional Commits](https://www.conventionalcommits.org/).

## License

[Apache License 2.0](LICENSE)
