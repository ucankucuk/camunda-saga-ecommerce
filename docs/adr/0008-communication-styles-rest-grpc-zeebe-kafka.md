# ADR-0008: REST at the edge, gRPC between services

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

Services interact in four different ways, and each has different needs:

1. **Clients call the system** (browsers, mobile apps, third parties). They need a widely supported,
   human-readable, self-documenting API.
2. **A service queries another service synchronously**, for example `order-service` needs product
   prices from `catalog-service` and the customer's shipping address from `customer-service` while
   an order is being placed. These calls are on the critical path, happen often and are made only by
   our own code.
3. **The saga tells a participant to do something** (reserve stock, authorize payment). This must
   survive crashes and be retried (ADR-0002, ADR-0007).
4. **A service announces that something happened** (order confirmed) to whoever is interested
   (ADR-0002, phase 5).

Using REST/JSON for everything is simple but gives up type-safe contracts and efficiency for
internal calls. Using gRPC for everything makes the public API harder to consume from browsers
and tools.

## Decision

| Interaction | Style | Technology |
|---|---|---|
| Client to system | Synchronous, resource oriented | **REST/JSON** through the API gateway, documented with OpenAPI |
| Service to service query | Synchronous RPC | **gRPC** with Protocol Buffers |
| Saga step / compensation | Orchestrated command, asynchronous | **Zeebe job workers** |
| Domain event | Publish/subscribe | **Kafka** (transactional outbox + Debezium) |

For gRPC:

- All `.proto` files live in one module, `libs/grpc-contracts`, packaged as
  `saga.<service>.v<major>` (for example `saga.catalog.v1`). The module generates the Java message
  classes and stubs; providers implement the server side, consumers use the generated client stubs.
- Servers and clients use Spring Boot's gRPC support (`spring-boot-starter-grpc-server` /
  `-client`). Every gRPC server also exposes the standard gRPC **health** and **reflection**
  services, so tools such as `grpcurl` can explore it.
- Each service that provides a gRPC API listens on its HTTP port + 1000 (for example
  `catalog-service`: HTTP 8088, gRPC 9088).
- **buf** lints the contracts and detects **breaking changes** against `main` in CI. A breaking
  change requires a new major version package (`v2`) instead of editing `v1`.
- gRPC is used only for **queries**. State changes that are part of the checkout go through the saga,
  so they get Zeebe's durability, retries and compensation instead of synchronous call chains.

## Consequences

- Internal contracts are typed, versioned and checked for compatibility automatically; generated
  code removes hand-written HTTP clients and DTO mapping on the consumer side.
- HTTP/2 and binary encoding make internal calls cheaper than JSON over HTTP/1.1.
- Developers need to learn Protocol Buffers, gRPC status codes, deadlines and `grpcurl`.
- The gateway continues to speak REST, so browsers and Swagger UI work unchanged.
- One more port per providing service; the Docker network and later Kubernetes services must expose it.

## Alternatives considered

- **REST/JSON everywhere:** simplest, but contracts are only as good as the OpenAPI discipline, and
  compatibility checks need extra tooling.
- **gRPC everywhere, including the edge:** needs gRPC-Web or transcoding for browsers; makes the public
  API harder to try out.
- **Messaging for queries (request/reply over Kafka):** adds latency and complexity for something that
  is naturally synchronous.
- **One `.proto` folder per provider service:** stronger ownership, but consumers would depend on
  provider modules or copy files; a single contracts module is simpler in a monorepo and buf can still
  enforce per-package rules.
