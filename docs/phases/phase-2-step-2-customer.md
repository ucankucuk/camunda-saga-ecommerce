# Phase 2, Step 2: customer-service (Customer aggregate, REST, gRPC)

> customer-service applies the template of [step 1](phase-2-step-1-catalog.md) to a second
> aggregate. This page covers only what is **new** compared to catalog-service. See the code map in
> [services/customer-service/README.md](../../services/customer-service/README.md).

## 0. Tests

| Test | Verifies |
|---|---|
| `domain/EmailAddressTest`, `PostalAddressTest`, `MoneyTest`, `CustomerTest` | Domain rules in plain Java |
| `adapter/out/persistence/CustomerPersistenceAdapterTests` | The aggregate, including the embedded address, is stored and restored |
| `adapter/in/web/CustomerApiTests` | Register, read, block and unblock; `400`, `404`, `409` as problem details |
| `adapter/in/grpc/CustomerGrpcServiceTests` | `GetCustomer` with `NOT_FOUND` and `INVALID_ARGUMENT` |
| `ArchitectureTest` | Hexagonal rules from phase 1 |

## 1. What is new compared to catalog-service

### A value object that normalizes its input

`EmailAddress` strips and lower-cases the value in its compact constructor. `Ada@Example.com` and
`ada@example.com` are therefore equal objects, the unique index on `customer.email` sees one value,
and the duplicate check in the service cannot be bypassed by changing case. The format check is
deliberately simple: a regular expression cannot prove that an address exists.

### A value object with several fields

`PostalAddress` groups recipient, street, city, postal code and country. The country must be an
ISO 3166-1 alpha-2 code from `Locale.getISOCountries`. The address has no identity: moving means
replacing the whole value with `changeShippingAddress`, never editing a single field.

### Status as an enum and commands that change state

`CustomerStatus` is `ACTIVE` or `BLOCKED`. `block()` and `unblock()` are business methods, and both
are idempotent. In the saga (phase 3) a blocked customer will make the order fail.

`ChangeCustomerStatusUseCase` shows the shape of every command on an existing aggregate:
**load, call a business method, save**. `CustomerService.change(id, Customer::block)` keeps that
shape in one place. The `@Version` column makes two concurrent changes fail instead of one silently
overwriting the other.

### Money without a shared kernel

`Money` is a copy of the catalog class, not a shared library. Each service owns its model
(ADR-0003, ADR-0004). Sharing domain classes between services couples their releases; the shared
part is the wire format (`saga.common.v1.Money`), not the Java class.

## 2. Persistence: an embedded value object

The address is stored in five `shipping_*` columns of the `customer` table
(`V2__create_customer.sql`). In JPA it is an `@Embeddable` (`ShippingAddressEmbeddable`) inside
`CustomerJpaEntity`, the persistence twin of the `PostalAddress` value object. The status is stored
as text with `@Enumerated(EnumType.STRING)` and a `CHECK` constraint. Never store enums by ordinal:
reordering the constants would change the meaning of existing rows.

`update(...)` copies only the fields that may change after registration. Name and email are
immutable in this step.

## 3. REST

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/customers` | `201` + `Location` | `400` invalid input, `409` email already registered |
| `GET` | `/api/customers/{id}` | `200` | `400` id not a UUID, `404` |
| `POST` | `/api/customers/{id}/block` | `200` | `404` |
| `POST` | `/api/customers/{id}/unblock` | `200` | `404` |

```json
{ "id": "3b0c...", "fullName": "Ada Lovelace", "email": "ada@example.com",
  "shippingAddress": { "recipient": "Ada Lovelace", "street": "Bağdat Cd. 1", "city": "İstanbul",
                       "postalCode": "34710", "countryCode": "TR" },
  "creditLimit": { "amount": "5000.00", "currency": "TRY" }, "status": "ACTIVE" }
```

Blocking is a POST to a sub-resource because it is a command with business meaning, not a field
update. The DTOs have `toDomain()` and `from(...)` methods, so the controller stays short.

## 4. gRPC

`GetCustomer` returns `NOT_FOUND` for an unknown customer (unlike `GetProducts`, which reports
missing ids in the response, because one missing customer is an error for the caller) and
`INVALID_ARGUMENT` for an id that is not a UUID. The domain status maps to the proto enum with an
exhaustive `switch`, so a new status cannot be forgotten.

`available_credit` is the full credit limit for now. Credit reservations arrive with the saga in
phase 3 and will reduce it.
