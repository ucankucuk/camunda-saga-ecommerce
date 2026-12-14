# inventory-service

Reserves and releases product stock.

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

## Package layout

```
io.github.ucankucuk.saga.inventory
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
