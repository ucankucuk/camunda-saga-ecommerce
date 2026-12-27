# Phase 2, Step 6: order-service (Order aggregate, gRPC clients, idempotency key)

> order-service is the first service that **calls other services**. It asks catalog-service for
> products and prices and customer-service for the customer, both over gRPC (ADR-0008). With it,
> phase 2 is complete. See the code map in
> [services/order-service/README.md](../../services/order-service/README.md).

## 0. Tests

| Test | Verifies |
|---|---|
| `domain/OrderTest`, `MoneyTest`, `IdempotencyKeyTest`, `PostalAddressTest` | Order invariants, total, confirm/reject, same-request check |
| `adapter/out/grpc/CatalogGrpcClientTest`, `CustomerGrpcClientTest` | Mapping of answers, deadline, `NOT_FOUND`, `UNAVAILABLE`, `INVALID_ARGUMENT` |
| `adapter/out/persistence/OrderPersistenceAdapterTests` | Order with ordered lines, rejection reason, orders of a customer |
| `adapter/in/web/OrderApiTests` | 201/200/409/422/503, catalog prices, address, saga outcome |
| `ArchitectureTest` | Hexagonal rules from phase 1 |

`FakeGrpcServers` starts one real gRPC server on a random port that implements both contracts from
in-memory maps. Tests can slow it down or make it fail, so deadlines and error mapping are tested
over a real network connection, not with mocks.

## 1. The Order aggregate

```
PENDING ─confirm─▶ CONFIRMED
   └─────reject──▶ REJECTED (reason)
```

- An order has at least one line, each product at most once, all prices in one currency.
- `OrderLine` is a **snapshot**: SKU, name and unit price are copied from the catalog when the order
  is placed. A later price change does not change existing orders.
- `total()` is computed from the lines, never stored or sent by the client.
- `confirm` and `reject` are idempotent; a second `reject` keeps the first reason. Once decided, the
  outcome cannot change (`409`).

## 2. Calling other services: ports and gRPC adapters

The application sees two outbound ports, `ProductCatalog` and `CustomerDirectory`. The gRPC details
stay in `adapter/out/grpc`:

- `GrpcClientConfiguration` creates the blocking stubs from Spring gRPC's `GrpcChannelFactory`; the
  channel names `catalog` and `customer` point to `spring.grpc.client.channel.<name>.target`.
- **Every call has a deadline** (`order.clients.*.deadline`, default 2 s), set per call with
  `stub.withDeadlineAfter(...)`. Without one, a hanging dependency would hold the request thread
  forever and the failure would spread.
- Status codes are translated into what the application understands:

| gRPC status | Meaning | Result |
|---|---|---|
| `OK` | answer | mapped to domain types (`Money.ofMinorUnits`) |
| `NOT_FOUND` (customer) | the customer does not exist | `Optional.empty()` → `422 UNKNOWN_CUSTOMER` |
| `INVALID_ARGUMENT` | we sent a bad request: our bug | `IllegalStateException` → `500` |
| `DEADLINE_EXCEEDED`, `UNAVAILABLE`, others | the dependency failed, may recover | `DependencyUnavailableException` → `503` + `Retry-After` |

Phase 4 adds Resilience4j (retry, circuit breaker) around these adapters; the ports do not change.

## 3. Placing an order

1. Look up the `Idempotency-Key`. Found: same customer and lines → return it (`200`); otherwise `409`.
2. Ask customer-service: unknown → `422 UNKNOWN_CUSTOMER`, blocked → `422 CUSTOMER_BLOCKED`.
3. Ask catalog-service: unknown ids → `422 UNKNOWN_PRODUCTS`, inactive → `422 INACTIVE_PRODUCTS`,
   different currencies → `422 MIXED_CURRENCIES`. The problem detail lists the `productIds`.
4. Build the lines from **catalog prices**. The request carries only product ids and quantities.
5. Use the given shipping address or the customer's stored one, save the order as `PENDING`.

`placeOrder` has **no surrounding database transaction**: no connection is held while waiting on the
network. Only the final `save` is a transaction. In phase 3 the order start also starts the checkout
saga in Camunda.

## 4. Idempotency key

The client generates a key once per checkout and sends it in the `Idempotency-Key` header on every
retry. `orders.idempotency_key` is unique:

| Situation | Result | HTTP |
|---|---|---|
| new key | validate and place | `201` |
| same key, same request | the existing order | `200` |
| same key, other customer or lines | `ConflictingOrderException` | `409` |
| two first requests at the same time | unique constraint stops the second | `409`, retry finds the first |
| first try failed with `503` | nothing was saved | retry with the same key places it |

Unlike payment and shipping (one per order id), an order has no natural business key before it
exists, so the client supplies one.

## 5. Persistence

`orders` ("order" is a reserved word) with an embedded shipping address and a `CHECK` that a reason
exists exactly for rejected orders. `order_line` is an `@ElementCollection` with `@OrderColumn`
(`line_no`), so lines come back in the order they were placed; `UNIQUE (order_id, product_id)`
mirrors the domain rule.

## 6. REST

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/orders` | `201` new, `200` existing | `400`, `409`, `422`, `503` |
| `GET` | `/api/orders/{id}` | `200` | `400`, `404` |
| `GET` | `/api/orders?customerId=` | `200` | `400` |
| `POST` | `/api/orders/{id}/confirm` | `200` | `404`, `409` |
| `POST` | `/api/orders/{id}/reject` | `200` | `400`, `404`, `409` |

`confirm` and `reject` belong to the saga; they are on REST for now so they can be tried by hand.
