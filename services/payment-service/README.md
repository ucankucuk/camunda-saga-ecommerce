# payment-service

Authorizes, captures, cancels and refunds the payment of an order through a payment provider. Built on
the template of [catalog-service](../catalog-service/README.md); the step guide is
[docs/phases/phase-2-step-4-payment.md](../../docs/phases/phase-2-step-4-payment.md).

| | |
|---|---|
| Port | `8083` |
| Database | `payment_db` (user `payment_service`) |
| API docs | <http://localhost:8083/swagger-ui.html> |
| Health | <http://localhost:8083/actuator/health> |
| Fake gateway | declines amounts above `PAYMENT_APPROVAL_LIMIT` (default `10000`) |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/payment-service
../../mvnw spring-boot:run
```

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/payments` | `201` new, `200` same payment again | `400`, `409` other amount for the order |
| `GET` | `/api/payments/{id}` | `200` | `400`, `404` |
| `GET` | `/api/payments?orderId=` | `200` | `400` |
| `POST` | `/api/payments/{id}/capture` \| `cancel` \| `refund` | `200`, idempotent | `404`, `409` transition not allowed |

```bash
curl -i -X POST localhost:8083/api/payments -H 'Content-Type: application/json' -d "{
  \"orderId\":\"$(uuidgen)\",\"customerId\":\"$(uuidgen)\",\"amount\":{\"amount\":\"249.90\",\"currency\":\"TRY\"}}"
curl -i -X POST localhost:8083/api/payments/<id>/capture
```

## Code map

```
io.github.ucankucuk.saga.payment
├── domain
│   ├── Payment                               aggregate root and state machine: capture(), cancel(), refund()
│   ├── PaymentStatus                         AUTHORIZED, DECLINED, CAPTURED, CANCELLED, REFUNDED
│   ├── PaymentId, OrderId, CustomerId
│   ├── Money
│   └── IllegalPaymentStateException
├── application
│   ├── port/in/AuthorizePaymentUseCase       one payment per order, idempotent
│   ├── port/in/PaymentLifecycleUseCase       capture / cancel / refund
│   ├── port/in/FindPaymentQuery
│   ├── port/out/PaymentRepository
│   ├── port/out/PaymentGateway               external provider, sealed Approved | Declined answer
│   ├── PaymentService
│   └── PaymentNotFoundException, ConflictingPaymentException
├── adapter
│   ├── in/web                                controller (201 vs 200), problem details
│   ├── out/gateway/FakePaymentGateway        approves up to a configurable limit
│   └── out/persistence                       JPA entity, unique order_id
└── config
```

## Tests

| Test | Kind |
|---|---|
| `domain/*Test` | Unit tests, no Spring |
| `adapter/out/gateway/FakePaymentGatewayTest` | Unit test of the adapter |
| `adapter/out/persistence/PaymentPersistenceAdapterTests` | Spring Boot + PostgreSQL (Testcontainers) |
| `adapter/in/web/PaymentApiTests` | Full HTTP round trip on a random port |
| `ArchitectureTest` | Hexagonal rules (ArchUnit) |
