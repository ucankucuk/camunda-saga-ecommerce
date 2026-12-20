# Phase 2, Step 4: payment-service (Payment state machine, payment gateway port)

> payment-service introduces the first aggregate whose behaviour is a **state machine**, and the
> first **outbound port to an external system** that is not a database. See the code map in
> [services/payment-service/README.md](../../services/payment-service/README.md).

## 0. Tests

| Test | Verifies |
|---|---|
| `domain/PaymentTest`, `MoneyTest` | Every allowed and forbidden transition, idempotent repetition |
| `adapter/out/gateway/FakePaymentGatewayTest` | The fake provider approves up to the limit and declines above it |
| `adapter/out/persistence/PaymentPersistenceAdapterTests` | Authorized and declined payments and status changes are stored |
| `adapter/in/web/PaymentApiTests` | Authorize (201/200), decline, capture, cancel, refund, `409` for forbidden transitions |
| `ArchitectureTest` | Hexagonal rules from phase 1 |

## 1. The state machine

```
(authorize) ─┬─▶ AUTHORIZED ─capture─▶ CAPTURED ─refund─▶ REFUNDED
             │        └──────cancel──▶ CANCELLED
             └─▶ DECLINED
```

`Payment` has one private method that all transitions use:

```java
private void transition(String action, PaymentStatus from, PaymentStatus to) {
    if (status == to) return;                       // already done: idempotent
    if (status != from) throw new IllegalPaymentStateException(id, status, action);
    status = to;
}
```

A forbidden transition (refund before capture, capture after cancel, anything after a decline) is a
business error, mapped to `409` with the current status as an extra problem detail property. The
parameterized `PaymentTest` lists every forbidden pair, so the state machine is documented by its
tests.

**Saga view:** `authorize` is a saga step; its compensation is `cancel` (before capture) or `refund`
(after capture). Both compensations are idempotent, as phase 4 requires.

## 2. The payment gateway port

`application.port.out.PaymentGateway` is the bank or payment service provider. Its answer is a
**sealed interface** with two records, `Approved(authorizationCode)` and `Declined(reason)`, and the
service handles it with an exhaustive `switch` pattern match: adding a third answer would not
compile until every caller handles it.

`adapter.out.gateway.FakePaymentGateway` approves amounts up to `payment.fake-gateway.approval-limit`
(default `10000`, env `PAYMENT_APPROVAL_LIMIT`) and declines larger ones. This lets us make a payment
fail on purpose when we test the compensation of the saga. A real provider would be one more adapter
of the same port; the application would not change.

## 3. Idempotent authorization: one payment per order

`payment.order_id` is unique. `authorize` first looks for the payment of the order:

| Situation | Result | HTTP |
|---|---|---|
| no payment yet | ask the gateway, store `AUTHORIZED` or `DECLINED` | `201` |
| same order, same amount and customer | return the stored payment, do not call the gateway | `200` |
| same order, other amount or customer | `ConflictingPaymentException` | `409` |
| two first requests at the same time | unique constraint stops the second | `409`, retry finds the first |

A declined payment is stored too. It is a business answer, not a technical failure: a retried saga
step must get the same "declined" again instead of asking the bank a second time.

## 4. REST

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/payments` | `201` new, `200` existing | `400`, `409` other amount |
| `GET` | `/api/payments/{id}` | `200` | `400`, `404` |
| `GET` | `/api/payments?orderId=` | `200`, zero or one payment | `400` |
| `POST` | `/api/payments/{id}/capture` | `200` | `404`, `409` |
| `POST` | `/api/payments/{id}/cancel` | `200` | `404`, `409` |
| `POST` | `/api/payments/{id}/refund` | `200` | `404`, `409` |
