# Phase 1 addendum: gRPC between services

**Goal:** prepare the internal, service-to-service API style before the domain logic is written in
phase 2. Clients keep using REST/JSON through the gateway; services query each other with **gRPC**.
The decision and its trade-offs are in [ADR-0008](../adr/0008-communication-styles-rest-grpc-zeebe-kafka.md).

---

## Step 1: Why gRPC, and why only inside the system

**What:** four communication styles, each used where it fits best.

| Who talks to whom | Style | Why |
|---|---|---|
| Client to system | REST/JSON + OpenAPI | Works in every browser and tool, easy to try with Swagger UI |
| Service to service query | gRPC | Typed contract, generated clients, HTTP/2, deadlines, compatibility checks |
| Saga step | Zeebe job | Durable, retried, compensable (phase 3) |
| Domain event | Kafka | Decoupled publish/subscribe (phase 5) |

**Why gRPC for internal queries:**

- **The contract is the source of truth.** A `.proto` file defines messages and RPCs; Java classes
  and client stubs are generated from it. A consumer cannot send a field the provider does not know.
- **Compatibility is checked by a machine.** Protocol Buffers evolve by adding fields with new
  numbers; `buf breaking` fails the build if a change would break existing clients.
- **Efficiency.** Binary encoding and HTTP/2 multiplexing make frequent internal calls cheaper than
  JSON over HTTP/1.1.
- **Built-in concepts for distributed calls:** deadlines (timeouts that propagate), standard status
  codes (`NOT_FOUND`, `UNAVAILABLE`, `DEADLINE_EXCEEDED`...), metadata for tracing.

**Why only queries:** a checkout that changes stock, payment and shipping must survive failures. Those
state changes go through the saga (Zeebe) so they are retried and compensated. A synchronous call
chain (`order -> inventory -> payment`) would fail as a whole whenever one link is down.

## Step 2: The contracts module

**What:** `libs/grpc-contracts` with three packages:

```
src/main/proto/saga/
├── common/v1/types.proto              Money, PostalAddress
├── catalog/v1/catalog_service.proto   CatalogService.GetProducts
└── customer/v1/customer_service.proto CustomerService.GetCustomer
```

**Why:**

- **Versioned packages** (`saga.catalog.v1`): a breaking change gets a new package (`v2`), so old and
  new clients can run side by side during a migration.
- **One module in the monorepo:** every consumer depends on the same generated code; no copying of
  `.proto` files between services.
- **Money as an integer in the minor unit** (`amount_minor = 1999` for 19.99): floating point numbers
  cannot represent most decimal amounts exactly.
- **Code generation in the Maven build:** the Spring Boot parent already configures the
  `protobuf-maven-plugin` with `protoc` and the gRPC Java plugin, so the module only declares it. The
  generated sources are in `target/generated-sources/protobuf`.

**Try it:**

```bash
./mvnw -pl libs/grpc-contracts install
ls libs/grpc-contracts/target/generated-sources/protobuf/io/github/ucankucuk/saga/contracts/catalog/v1
```

Open `CatalogServiceGrpc.java`: it contains the server base class (`CatalogServiceImplBase`) and the
client stubs (`newBlockingStub`, `newStub`, `newFutureStub`).

## Step 3: gRPC servers in catalog-service and customer-service

**What:** an inbound adapter per service, for example
`catalog-service/.../adapter/in/grpc/CatalogGrpcService.java`, annotated with `@GrpcService`.
Configuration in `application.yaml`:

```yaml
spring:
  grpc:
    server:
      port: ${GRPC_PORT:9088}   # HTTP port + 1000
      health:
        enabled: true
      reflection:
        enabled: true
```

**Why:**

- **Spring Boot 4.2 supports gRPC directly** (`spring-boot-starter-grpc-server`): it creates the Netty
  server, registers every `@GrpcService` bean, adds metrics and tracing (Micrometer observations) and
  shuts the server down gracefully.
- **The gRPC adapter is an inbound adapter** like a REST controller (ADR-0004). In phase 2 it will
  translate protobuf messages to use case calls and domain errors to gRPC status codes.
- **Health service** (`grpc.health.v1.Health`): the standard way for load balancers and Kubernetes
  to probe a gRPC server.
- **Reflection service:** lets tools discover the API at runtime, so you can explore it without the
  `.proto` files.
- Until phase 2, the RPCs answer `UNIMPLEMENTED`, the status that the generated base class returns
  for every method that is not overridden.

**Try it** (with [grpcurl](https://github.com/fullstorydev/grpcurl) installed and the infrastructure
running):

```bash
make run-catalog-service
grpcurl -plaintext localhost:9088 list
grpcurl -plaintext localhost:9088 describe saga.catalog.v1.CatalogService
grpcurl -plaintext localhost:9088 grpc.health.v1.Health/Check
grpcurl -plaintext -d '{"product_ids": ["p-1"]}' localhost:9088 saga.catalog.v1.CatalogService/GetProducts
# -> ERROR: Code: Unimplemented (until phase 2)
```

The test `GrpcServerTests` does the same programmatically: it starts the service on a random gRPC
port, checks the health status over a real channel and asserts that the contract is registered.

## Step 4: Contract checks in CI

**What:** a `Lint gRPC contracts` job in `.github/workflows/ci.yml` using `bufbuild/buf-action`.

**Why:**

- `buf lint` enforces naming and structure conventions (for example `GetProductsRequest` /
  `GetProductsResponse` for `GetProducts`, enum zero values named `*_UNSPECIFIED`).
- `buf format` keeps the files canonically formatted, like Spotless does for Java.
- `buf breaking` compares the contracts with the base branch of the pull request and fails on changes
  that would break clients, such as removing a field or changing its number or type.

**Try it** (with [buf](https://buf.build/docs/installation)):

```bash
cd libs/grpc-contracts
buf lint
buf format -d
```

Then change a field number in `catalog_service.proto` and compare with `main` (exported first, because
buf cannot read this repository's SHA-256 git objects directly):

```bash
rm -rf /tmp/contracts-main && mkdir -p /tmp/contracts-main
git archive origin/main libs/grpc-contracts | tar -x -C /tmp/contracts-main
buf breaking --against /tmp/contracts-main/libs/grpc-contracts
```

## What you should understand now

- When to use REST, gRPC, Zeebe jobs and Kafka in this system, and why.
- How a `.proto` file becomes Java classes and stubs during the Maven build.
- How a Spring Boot service exposes a gRPC API, health and reflection.
- How contract compatibility is protected automatically.

## Next: Phase 2

The gRPC RPCs get real implementations on top of the catalog and customer domain models, and
`order-service` calls them with deadlines while placing an order.
