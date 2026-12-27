# order-service

Places orders after checking the customer and the products with their owning services over gRPC, and
records the outcome of the checkout saga. Built on the template of
[catalog-service](../catalog-service/README.md); the step guide is
[docs/phases/phase-2-step-6-order.md](../../docs/phases/phase-2-step-6-order.md).

| | |
|---|---|
| Port | `8081` |
| Database | `order_db` (user `order_service`) |
| API docs | <http://localhost:8081/swagger-ui.html> |
| Health | <http://localhost:8081/actuator/health> |
| gRPC clients | catalog `CATALOG_GRPC_TARGET` (default `static://localhost:9088`), customer `CUSTOMER_GRPC_TARGET` (default `static://localhost:9087`) |
| Deadlines | `CATALOG_GRPC_DEADLINE`, `CUSTOMER_GRPC_DEADLINE` (default `2s`) |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`. Placing an order
needs catalog-service and customer-service running as well.

```bash
cd services/order-service
../../mvnw spring-boot:run
```

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/orders` (header `Idempotency-Key`) | `201` new, `200` same key again | `400`, `409` key reused for another order, `422` customer or products not allowed, `503` dependency unavailable |
| `GET` | `/api/orders/{id}` | `200` | `400`, `404` |
| `GET` | `/api/orders?customerId=` | `200` | `400` |
| `POST` | `/api/orders/{id}/confirm` | `200`, idempotent | `404`, `409` |
| `POST` | `/api/orders/{id}/reject` `{reason}` | `200`, idempotent | `400`, `404`, `409` |

```bash
curl -i -X POST localhost:8081/api/orders -H 'Content-Type: application/json' \
  -H "Idempotency-Key: $(uuidgen)" -d '{"customerId":"<customer id>",
  "lines":[{"productId":"<product id>","quantity":2}]}'
```

## Code map

```
io.github.ucankucuk.saga.order
├── domain
│   ├── Order                                 aggregate root: lines, total(), confirm(), reject(reason)
│   ├── OrderLine                             product snapshot: sku, name, unit price, quantity
│   ├── OrderStatus                           PENDING, CONFIRMED, REJECTED
│   ├── OrderId, CustomerId, ProductId, IdempotencyKey
│   ├── Money, PostalAddress
│   └── IllegalOrderStateException
├── application
│   ├── port/in/PlaceOrderUseCase             validates with catalog and customer, idempotent per key
│   ├── port/in/OrderOutcomeUseCase           confirm / reject, used by the saga in phase 3
│   ├── port/in/FindOrderQuery
│   ├── port/out/OrderRepository
│   ├── port/out/ProductCatalog               catalog-service
│   ├── port/out/CustomerDirectory            customer-service
│   ├── OrderService                          no DB transaction around remote calls
│   └── OrderPlacementRejectedException (422), ConflictingOrderException, DependencyUnavailableException (503), OrderNotFoundException
├── adapter
│   ├── in/web                                controller (201 vs 200), problem details
│   ├── out/grpc                              blocking stubs, per-call deadline, status code mapping
│   └── out/persistence                       orders + order_line (element collection), unique idempotency_key
└── config
```

## Tests

| Test | Kind |
|---|---|
| `domain/*Test` | Unit tests, no Spring |
| `adapter/out/grpc/*GrpcClientTest` | Client against a real gRPC server (`FakeGrpcServers`), no Spring |
| `adapter/out/persistence/OrderPersistenceAdapterTests` | Spring Boot + PostgreSQL (Testcontainers) |
| `adapter/in/web/OrderApiTests` | Full HTTP round trip, gRPC to fake catalog and customer services |
| `ArchitectureTest` | Hexagonal rules (ArchUnit) |
