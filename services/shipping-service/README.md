# shipping-service

Creates, dispatches, delivers and cancels the shipment of an order through a carrier. Built on the
template of [catalog-service](../catalog-service/README.md); the step guide is
[docs/phases/phase-2-step-5-shipping.md](../../docs/phases/phase-2-step-5-shipping.md).

| | |
|---|---|
| Port | `8084` |
| Database | `shipping_db` (user `shipping_service`) |
| API docs | <http://localhost:8084/swagger-ui.html> |
| Health | <http://localhost:8084/actuator/health> |
| Fake carrier | hands out tracking numbers like `SAGA-0012345678` |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/shipping-service
../../mvnw spring-boot:run
```

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/shipments` | `201` new, `200` same shipment again | `400`, `409` other address for the order |
| `GET` | `/api/shipments/{id}` | `200` | `400`, `404` |
| `GET` | `/api/shipments?orderId=` | `200` | `400` |
| `POST` | `/api/shipments/{id}/dispatch` \| `deliver` \| `cancel` | `200`, idempotent | `404`, `409` transition not allowed |

```bash
curl -i -X POST localhost:8084/api/shipments -H 'Content-Type: application/json' -d "{
  \"orderId\":\"$(uuidgen)\",\"address\":{\"recipient\":\"Ada Lovelace\",\"street\":\"Bagdat Cd. 1\",
  \"city\":\"Istanbul\",\"postalCode\":\"34710\",\"countryCode\":\"TR\"}}"
curl -i -X POST localhost:8084/api/shipments/<id>/dispatch
```

## Code map

```
io.github.ucankucuk.saga.shipping
├── domain
│   ├── Shipment                              aggregate root and state machine: dispatch(), deliver(), cancel()
│   ├── ShipmentStatus                        CREATED, DISPATCHED, DELIVERED, CANCELLED
│   ├── ShipmentId, OrderId
│   ├── PostalAddress, TrackingNumber         value objects
│   └── IllegalShipmentStateException
├── application
│   ├── port/in/CreateShipmentUseCase         one shipment per order, idempotent
│   ├── port/in/ShipmentLifecycleUseCase      dispatch / deliver / cancel
│   ├── port/in/FindShipmentQuery
│   ├── port/out/ShipmentRepository
│   ├── port/out/Carrier                      parcel service, returns the tracking number
│   ├── ShippingService
│   └── ShipmentNotFoundException, ConflictingShipmentException
├── adapter
│   ├── in/web                                controller (201 vs 200), problem details
│   ├── out/carrier/FakeCarrier               unique tracking numbers
│   └── out/persistence                       JPA entity, embedded address, unique order_id
└── config
```

## Tests

| Test | Kind |
|---|---|
| `domain/*Test` | Unit tests, no Spring |
| `adapter/out/carrier/FakeCarrierTest` | Unit test of the adapter |
| `adapter/out/persistence/ShipmentPersistenceAdapterTests` | Spring Boot + PostgreSQL (Testcontainers) |
| `adapter/in/web/ShipmentApiTests` | Full HTTP round trip on a random port |
| `ArchitectureTest` | Hexagonal rules (ArchUnit) |
