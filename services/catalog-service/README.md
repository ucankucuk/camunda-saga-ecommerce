# catalog-service

Manages products and prices.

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

## Package layout

```
io.github.ucankucuk.saga.catalog
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, gRPC services, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
