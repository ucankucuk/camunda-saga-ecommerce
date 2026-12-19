# catalog-service

Manages products and prices. This service is the **reference implementation** for phase 2: the other
services follow the same structure, naming and testing approach.

| | |
|---|---|
| HTTP port | `8088` |
| gRPC port | `9088` (`saga.catalog.v1.CatalogService`, health, reflection) |
| Database | `catalog_db` (user `catalog_service`) |
| API docs | <http://localhost:8088/swagger-ui.html> |
| Health | <http://localhost:8088/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/catalog-service
../../mvnw spring-boot:run
```

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/products` | `201` + `Location` | `400` invalid input, `409` duplicate SKU |
| `GET` | `/api/products/{id}` | `200` | `404` |
| `GET` | `/api/products?ids=a,b` | `200`, existing products only | |
| gRPC | `CatalogService/GetProducts` | products + `missing_product_ids` | `INVALID_ARGUMENT` for non-UUID ids |

```bash
curl -i -X POST localhost:8088/api/products -H 'Content-Type: application/json' \
  -d '{"sku":"MUG-BLUE","name":"Blue Mug","price":{"amount":"12.50","currency":"EUR"}}'
grpcurl -plaintext -d '{"product_ids":["<id>"]}' localhost:9088 saga.catalog.v1.CatalogService/GetProducts
```

Errors are RFC 9457 problem details (`application/problem+json`).

## Code map (use it as a template)

```
io.github.ucankucuk.saga.catalog
├── domain                                   plain Java, no framework imports
│   ├── Product                              aggregate root: create(), restore(), business methods, no setters
│   ├── ProductId                            strongly typed id (record around UUID)
│   ├── Sku                                  value object validated in its constructor
│   └── Money                                BigDecimal + Currency, scale normalized, toMinorUnits()
├── application
│   ├── port/in/CreateProductUseCase         inbound port + nested command record
│   ├── port/in/FindProductsQuery            inbound port for reads
│   ├── port/out/ProductRepository           outbound port, implemented by the persistence adapter
│   ├── ProductService                       implements the inbound ports, @Transactional
│   └── ProductNotFoundException, DuplicateSkuException
├── adapter
│   ├── in/web                               controller, request/response DTOs, problem details advice
│   ├── in/grpc/CatalogGrpcService           protobuf <-> domain, errors as gRPC Status
│   └── out/persistence                      JPA entity, Spring Data repository, mapping adapter
└── config
```

| Pattern | Where to look |
|---|---|
| Always-valid value object | `domain/Sku`, `domain/Money` |
| Aggregate with factory and restore | `domain/Product` |
| Use case with command object | `application/port/in/CreateProductUseCase` |
| Domain error to HTTP status | `adapter/in/web/RestExceptionHandler` |
| Domain error to gRPC status | `adapter/in/grpc/CatalogGrpcService` |
| Separate JPA entity and mapping | `adapter/out/persistence/ProductPersistenceAdapter` |
| Flyway migration matching `ddl-auto: validate` | `resources/db/migration/V2__create_product.sql` |

## Tests

| Test | Kind |
|---|---|
| `domain/*Test` | Unit tests, no Spring, milliseconds |
| `adapter/out/persistence/ProductPersistenceAdapterTests` | Spring Boot + PostgreSQL (Testcontainers) |
| `adapter/in/web/ProductApiTests` | Full HTTP round trip on a random port |
| `adapter/in/grpc/CatalogGrpcServiceTests` | Real gRPC channel on a random port |
| `ArchitectureTest` | Hexagonal rules (ArchUnit) |
