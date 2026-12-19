# Phase 2, Step 1: catalog-service (Product aggregate, REST, gRPC)

> catalog-service is the **reference implementation** of phase 2. This page explains what it
> contains and why, so that the other services can follow the same approach. The acceptance tests
> were written first and define what is correct. See the code map in
> [services/catalog-service/README.md](../../services/catalog-service/README.md).

## 0. Tests

| Test | Verifies |
|---|---|
| `domain/SkuTest`, `MoneyTest`, `ProductTest` | Domain rules in plain Java, no Spring |
| `adapter/out/persistence/ProductPersistenceAdapterTests` | The aggregate is stored and restored completely |
| `adapter/in/web/ProductApiTests` | REST API: status codes, JSON shape, problem details |
| `adapter/in/grpc/CatalogGrpcServiceTests` | gRPC `GetProducts` over a real channel |
| `ArchitectureTest` | Hexagonal rules from phase 1 |

The commits on this step follow the layers from the inside out: tests, domain, application,
persistence, REST, gRPC. Building another service in the same order keeps every step small.

## 1. Domain (`...catalog.domain`)

Business rules come first because they are independent of any framework; outer layers only translate.

- **`ProductId`**: record wrapping a `UUID`; `newId()`, `of(String)`, `toString()` returns the UUID.
  A dedicated type prevents mixing up identifiers of different aggregates.
- **`Sku`**: record validated in its compact constructor: 3-32 characters of `A-Z`, `0-9`, `-`.
  An invalid instance can never exist (*always-valid domain model*).
- **`Money`**: record of `BigDecimal` and `java.util.Currency`; `Money.of("19.99", "EUR")`. Not null,
  not negative, no more decimals than the currency allows. Normalize the scale so that `10` and
  `10.00 TRY` are equal (record `equals` uses `BigDecimal.equals`, which compares the scale).
  `toMinorUnits()` returns `1999` for `19.99 EUR`. Never use `double` for money.
- **`Product`** (aggregate root, `final`): `create(sku, name, price)` (new id, active) and
  `restore(...)` (rebuild stored state). The name is stripped, not blank, at most 200 characters.
  `changePrice` must keep the currency. `activate()` / `deactivate()`. No public setters: state only
  changes through meaningful business methods that protect the invariants.

## 2. Application (`...catalog.application`)

- `port.in.CreateProductUseCase` with `Product createProduct(CreateProductCommand)` and the nested
  `record CreateProductCommand(Sku sku, String name, Money price)`.
- `port.in.FindProductsQuery` with `getProduct(ProductId)` (throws `ProductNotFoundException`) and
  `findProducts(Collection<ProductId>)` (skips unknown ids).
- `port.out.ProductRepository` with `save`, `findById`, `findAllById`, `existsBySku`.
- `ProductNotFoundException`, `DuplicateSkuException`, and a `@Service @Transactional` class that
  implements both inbound ports and rejects duplicate SKUs.

Ports keep adapters independent of each other: the REST controller never sees the repository.

## 3. Persistence adapter (`...catalog.adapter.out.persistence`)

- Flyway migration `V2__create_product.sql`: table `product`, unique `sku`, `NUMERIC` price,
  `VARCHAR(3)` currency, `version` column for optimistic locking.
- A separate JPA entity, a Spring Data repository and an adapter implementing `ProductRepository`
  that maps between entity and domain (`Product.restore`). `save` must update existing products.
- The domain class is not annotated with `@Entity`: JPA needs a no-argument constructor and mutable
  fields, which conflicts with an always-valid model. `ddl-auto: validate` reports any mismatch
  between the migration and the entity at startup.

## 4. REST adapter (`...catalog.adapter.in.web`)

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/products` | `201` + `Location` + body | `400` invalid input, `409` duplicate SKU |
| `GET` | `/api/products/{id}` | `200` | `404` |
| `GET` | `/api/products?ids=a,b,c` | `200`, existing products only | |

```json
{ "id": "6f1c...", "sku": "TSHIRT-RED-M", "name": "Red T-Shirt",
  "price": { "amount": "19.99", "currency": "EUR" }, "active": true }
```

Use request/response DTO records, send the amount as a string, validate with Bean Validation, map
domain `IllegalArgumentException` to `400`, and return errors as RFC 9457 problem details
(`ProblemDetail` from a `@RestControllerAdvice`).

## 5. gRPC adapter (`...catalog.adapter.in.grpc.CatalogGrpcService`)

Override `getProducts`: convert ids (non-UUID → `Status.INVALID_ARGUMENT` via
`responseObserver.onError`), call `FindProductsQuery`, return found products and the
`missing_product_ids`, send the price as `saga.common.v1.Money` (`amount_minor`). The generated
proto class is also called `Product`; use a fully qualified name for one of them.

## 6. Applying the template to another service

1. Write the acceptance tests for the new aggregate first (copy the structure of the catalog tests).
2. Domain: value objects and the aggregate, with `create` and `restore`.
3. Application: inbound ports with command records, outbound repository port, service.
4. Persistence: Flyway migration, JPA entity, Spring Data repository, mapping adapter.
5. REST: DTOs, controller, problem details advice.
6. gRPC, where the service provides an internal query API.
