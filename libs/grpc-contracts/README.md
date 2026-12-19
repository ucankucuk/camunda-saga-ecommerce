# grpc-contracts

Protocol Buffers contracts for synchronous service-to-service queries (see
[ADR-0008](../../docs/adr/0008-communication-styles-rest-grpc-zeebe-kafka.md)), and the Java message
classes and gRPC stubs generated from them during the Maven build.

| Package | Service | Provider | Consumers |
|---|---|---|---|
| `saga.catalog.v1` | `CatalogService` | catalog-service (gRPC port 9088) | order-service |
| `saga.customer.v1` | `CustomerService` | customer-service (gRPC port 9087) | order-service |

## Rules

- Packages are versioned: `saga.<service>.v<major>`. A breaking change goes into a new `v2` package.
- CI runs `buf lint` and `buf breaking` against `main`. Run them locally with
  [buf](https://buf.build/docs/installation):

  ```bash
  cd libs/grpc-contracts
  buf lint
  # buf cannot read this repository as a git input (SHA-256 object format), so export main first
  rm -rf /tmp/contracts-main && mkdir -p /tmp/contracts-main
  git archive origin/main libs/grpc-contracts | tar -x -C /tmp/contracts-main
  buf breaking --against /tmp/contracts-main/libs/grpc-contracts
  ```
- Shared value types (`Money`, `PostalAddress`) live in `saga.common.v1`. Money is an integer amount in
  the minor currency unit, never a floating point number.

## Exploring a running service

Every gRPC server exposes reflection and health, so [grpcurl](https://github.com/fullstorydev/grpcurl)
works without the `.proto` files:

```bash
grpcurl -plaintext localhost:9088 list
grpcurl -plaintext localhost:9088 grpc.health.v1.Health/Check
```
