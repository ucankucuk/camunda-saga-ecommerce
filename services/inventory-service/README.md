# inventory-service

Tracks the stock of each product and reserves units for orders. Built on the template of
[catalog-service](../catalog-service/README.md); the step guide is
[docs/phases/phase-2-step-3-inventory.md](../../docs/phases/phase-2-step-3-inventory.md).

| | |
|---|---|
| Port | `8082` |
| Database | `inventory_db` (user `inventory_service`) |
| API docs | <http://localhost:8082/swagger-ui.html> |
| Health | <http://localhost:8082/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/inventory-service
../../mvnw spring-boot:run
```

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/stock-items` | `201` + `Location` | `400`, `409` already tracked |
| `GET` | `/api/stock-items/{productId}` | `200` | `400`, `404` |
| `POST` | `/api/stock-items/{productId}/receipts` | `200` | `400`, `404` |
| `PUT` | `/api/stock-items/{productId}/reservations/{orderId}` | `200`, idempotent | `404`, `409` insufficient stock or other quantity |
| `DELETE` | `/api/stock-items/{productId}/reservations/{orderId}` | `204`, idempotent | `404` |

```bash
P=$(uuidgen); O=$(uuidgen)
curl -i -X POST localhost:8082/api/stock-items -H 'Content-Type: application/json' \
  -d "{\"productId\":\"$P\",\"quantity\":10}"
curl -i -X PUT localhost:8082/api/stock-items/$P/reservations/$O -H 'Content-Type: application/json' \
  -d '{"quantity":4}'
curl -i -X DELETE localhost:8082/api/stock-items/$P/reservations/$O
```

## Code map

```
io.github.ucankucuk.saga.inventory
├── domain
│   ├── StockItem                             aggregate root: receive(), reserve(), release(), invariant
│   ├── Reservation                           value object: order id + quantity
│   ├── ProductId, OrderId                    references to aggregates of other services
│   └── InsufficientStockException, ConflictingReservationException
├── application
│   ├── port/in/RegisterStockItemUseCase
│   ├── port/in/ReceiveStockUseCase
│   ├── port/in/StockReservationUseCase       reserve / release, both idempotent
│   ├── port/in/FindStockItemQuery
│   ├── port/out/StockItemRepository
│   ├── InventoryService                      load, change, save
│   └── StockItemNotFoundException, DuplicateStockItemException
├── adapter
│   ├── in/web                                controller, DTOs, problem details with extra properties
│   └── out/persistence                       JPA entity with @ElementCollection of reservations
└── config
```

## Tests

| Test | Kind |
|---|---|
| `domain/*Test` | Unit tests, no Spring |
| `adapter/out/persistence/StockItemPersistenceAdapterTests` | Spring Boot + PostgreSQL (Testcontainers) |
| `adapter/in/web/StockItemApiTests` | Full HTTP round trip on a random port |
| `ArchitectureTest` | Hexagonal rules (ArchUnit) |
