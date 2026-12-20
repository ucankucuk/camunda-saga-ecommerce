# Phase 2, Step 3: inventory-service (StockItem aggregate, reservations)

> inventory-service applies the template of [step 1](phase-2-step-1-catalog.md) to the first
> aggregate whose main job is to **protect an invariant under change**: a product must never be
> reserved more often than it is in stock. See the code map in
> [services/inventory-service/README.md](../../services/inventory-service/README.md).

## 0. Tests

| Test | Verifies |
|---|---|
| `domain/StockItemTest`, `ReservationTest` | Stock rules: receive, reserve, release, idempotency, the invariant |
| `adapter/out/persistence/StockItemPersistenceAdapterTests` | The aggregate with its reservation rows is stored and restored |
| `adapter/in/web/StockItemApiTests` | REST API including repeated reservations and `409` with problem details |
| `ArchitectureTest` | Hexagonal rules from phase 1 |

inventory-service has no gRPC API: nobody needs to query stock synchronously (ADR-0008). In phase 3
the saga reserves stock through a Zeebe job worker that calls the same inbound port.

## 1. Domain

- **`StockItem`** (aggregate root) holds the quantity on hand and the reservations of one product.
  `available = onHand - reserved`. The constructor rejects stored state where the reserved quantity
  exceeds the stock, so the invariant also holds for data that comes back from the database.
- **`Reservation`** (value object): order id and a positive quantity. It has no lifecycle of its
  own, so it is not an aggregate and has no repository.
- **`ProductId`, `OrderId`**: references to aggregates of *other* services. Inventory stores only
  the id, never a copy of the product or order (ADR-0003).
- **`InsufficientStockException`, `ConflictingReservationException`**: business rule violations
  raised by the domain itself. They carry data (`requested`, `available`) that the REST adapter
  passes to the client.

### Idempotency: why repeating must be safe

A saga step can run twice: a job worker may crash after reserving but before reporting success, and
Camunda then hands the job out again. So:

| Call | First time | Repeated |
|---|---|---|
| `reserve(order, 3)` | holds 3 units | no effect |
| `reserve(order, 2)` after `reserve(order, 3)` | | `ConflictingReservationException` |
| `release(order)` | gives the units back | no effect |
| `release(unknownOrder)` | no effect | no effect |

`release` is the **compensation** of `reserve` in phase 4. A compensation may even run for an order
that never reserved anything, so it must not fail.

## 2. Persistence: an element collection

`stock_item` holds the stock, `stock_reservation` one row per product and order with a composite
primary key `(product_id, order_id)`, so the database also refuses a duplicate reservation.

In JPA the reservations are an `@ElementCollection` of `ReservationEmbeddable` inside
`StockItemJpaEntity`. An element collection belongs to its owner: it is loaded, saved and deleted
with it and needs no repository, which matches the aggregate boundary. Hibernate replaces the rows
of a changed collection; for a handful of reservations per product that is fine.

A change to the collection increments the owner's `@Version`. Two transactions that reserve the last
units of the same product at the same time therefore cannot both succeed: the second update finds an
old version and fails with an optimistic locking error, which the REST adapter maps to `409`.

## 3. REST

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/stock-items` | `201` + `Location` | `400`, `409` already tracked |
| `GET` | `/api/stock-items/{productId}` | `200` | `400`, `404` |
| `POST` | `/api/stock-items/{productId}/receipts` | `200` | `400`, `404` |
| `PUT` | `/api/stock-items/{productId}/reservations/{orderId}` | `200` | `400`, `404`, `409` |
| `DELETE` | `/api/stock-items/{productId}/reservations/{orderId}` | `204` | `400`, `404` |

The reservation is a `PUT` because the client names the resource (the order id) and repeating the
request has the same effect: HTTP's own definition of idempotency. A goods receipt is a `POST`,
because sending it twice really adds the goods twice.

```json
{ "type": "about:blank", "title": "Insufficient stock", "status": 409,
  "detail": "Product 6f1c...: 4 requested, only 3 available",
  "productId": "6f1c...", "requestedQuantity": 4, "availableQuantity": 3 }
```

Problem details may carry extra properties (`ProblemDetail.setProperty`), so clients can react
without parsing the message.

## 4. What comes in phase 3

The saga will reserve all lines of an order. The job worker will call `StockReservationUseCase` once
per line; if one line fails, the compensation releases the lines that were already reserved.
