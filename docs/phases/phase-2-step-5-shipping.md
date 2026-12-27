# Phase 2, Step 5: shipping-service (Shipment state machine, carrier port, pivot step)

> shipping-service repeats the state machine and outbound port patterns of payment-service and adds
> one new saga idea: a step that **cannot be compensated** once it has happened. See the code map in
> [services/shipping-service/README.md](../../services/shipping-service/README.md).

## 0. Tests

| Test | Verifies |
|---|---|
| `domain/ShipmentTest`, `TrackingNumberTest`, `PostalAddressTest` | Every allowed and forbidden transition, idempotent repetition, value object rules |
| `adapter/out/carrier/FakeCarrierTest` | The fake carrier hands out distinct tracking numbers |
| `adapter/out/persistence/ShipmentPersistenceAdapterTests` | The shipment, its address and tracking number are stored |
| `adapter/in/web/ShipmentApiTests` | Create (201/200/409), dispatch, deliver, cancel, `409` for cancel after dispatch |
| `ArchitectureTest` | Hexagonal rules from phase 1 |

## 1. The state machine

```
CREATED ─dispatch─▶ DISPATCHED ─deliver─▶ DELIVERED
   └────cancel───▶ CANCELLED
```

Every transition is idempotent: calling it again in the target state does nothing. `dispatch`
keeps the **first** tracking number, so a retried request never reports a second one. A forbidden
transition throws `IllegalShipmentStateException`, mapped to `409` with `currentStatus` in the
problem detail.

`Shipment.restore` checks one more invariant: a `DISPATCHED` or `DELIVERED` shipment must have a
tracking number. Broken stored data fails when it is loaded, not somewhere later.

## 2. The pivot step of the saga

In the checkout saga the steps run in this order: reserve stock, authorize payment, create the
shipment, dispatch it. Everything before dispatch can be undone (release stock, cancel payment,
cancel shipment). **Dispatch cannot:** once the carrier has the parcel, `cancel` returns `409`.

In saga terms dispatch is the **pivot transaction**: the steps before it are *compensatable*, the
steps after it are *retriable* and must eventually succeed (deliver, capture the payment). Phase 3
and 4 model the BPMN so that every failure before the pivot compensates and every failure after it
retries.

## 3. The carrier port

`application.port.out.Carrier` is the parcel service; `handOver(shipment)` returns the
`TrackingNumber` it assigned. `adapter.out.carrier.FakeCarrier` hands out unique numbers like
`SAGA-0012345678`. A real carrier would be one more adapter of the same port.

`ShippingService.dispatch` only asks the carrier while the shipment still waits for dispatch:

```java
var tracking = shipment.awaitsDispatch() ? carrier.handOver(shipment) : null;
shipment.dispatch(tracking);
```

A retried dispatch therefore does not hand the parcel over twice.

## 4. Idempotent creation: one shipment per order

`shipment.order_id` is unique. `createShipment` first looks for the shipment of the order:

| Situation | Result | HTTP |
|---|---|---|
| no shipment yet | store a `CREATED` shipment | `201` |
| same order, same address | return the stored shipment | `200` |
| same order, other address | `ConflictingShipmentException` | `409` |
| two first requests at the same time | unique constraint stops the second | `409`, retry finds the first |

## 5. Persistence

The address is an `@Embeddable` (columns `address_*`), the tracking number a nullable unique
column, and the status a `VARCHAR` with a `CHECK` constraint. `@Version` protects against lost
updates; a concurrent change is a `409`.

## 6. REST

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/shipments` | `201` new, `200` existing | `400`, `409` other address |
| `GET` | `/api/shipments/{id}` | `200` | `400`, `404` |
| `GET` | `/api/shipments?orderId=` | `200`, zero or one shipment | `400` |
| `POST` | `/api/shipments/{id}/dispatch` | `200`, tracking number set | `404`, `409` |
| `POST` | `/api/shipments/{id}/deliver` | `200` | `404`, `409` |
| `POST` | `/api/shipments/{id}/cancel` | `200` | `404`, `409` after dispatch |
