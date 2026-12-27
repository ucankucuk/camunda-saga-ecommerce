# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Phase 1 (foundation): project vision and roadmap, Maven multi-module build on Java 25 and
  Spring Boot 4.2, skeletons of all services, Docker Compose stack (Camunda 8, PostgreSQL, Kafka),
  quality gates, CI and repository standards.
- gRPC for internal service-to-service queries (ADR-0008): `grpc-contracts` module with versioned
  Protocol Buffers contracts, gRPC servers with health and reflection in catalog-service and
  customer-service, and buf lint and breaking-change checks in CI.

- Phase 2, step 1: catalog-service with the Product aggregate, REST API with problem details,
  JPA persistence with Flyway and the GetProducts gRPC endpoint, as the reference implementation
  for the other services.
- Phase 2, step 2: customer-service with the Customer aggregate (email and postal address value
  objects, block and unblock), REST API, JPA persistence with an embedded address and the
  GetCustomer gRPC endpoint.
- Phase 2, step 3: inventory-service with the StockItem aggregate, idempotent stock reservations
  and releases, a REST API that reports insufficient stock as problem details, and JPA persistence
  of the reservations as an element collection.
- Phase 2, step 4: payment-service with the Payment state machine (authorize, capture, cancel,
  refund), one idempotent payment per order, a payment gateway port with a fake provider that
  declines amounts above a configurable limit, and a REST API.
- Phase 2, step 5: shipping-service with the Shipment state machine (create, dispatch, deliver,
  cancel), one idempotent shipment per order, a carrier port with a fake carrier that hands out
  tracking numbers, and a REST API that refuses to cancel a dispatched shipment.
- Phase 2, step 6: order-service with the Order aggregate (catalog price snapshots, confirm and
  reject), gRPC clients for catalog-service and customer-service with per-call deadlines and status
  code mapping, idempotent placement with an Idempotency-Key header, and a REST API.

### Changed

- The Maven Enforcer no longer runs the dependency convergence rule.
