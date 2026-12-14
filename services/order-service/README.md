# order-service

Owns the order aggregate and starts the checkout saga.

| | |
|---|---|
| Port | `8081` |
| Database | `order_db` (user `order_service`) |
| API docs | <http://localhost:8081/swagger-ui.html> |
| Health | <http://localhost:8081/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/order-service
../../mvnw spring-boot:run
```

## Package layout

```
io.github.ucankucuk.saga.order
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
