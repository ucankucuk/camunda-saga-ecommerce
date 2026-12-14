# shipping-service

Schedules and cancels shipments.

| | |
|---|---|
| Port | `8084` |
| Database | `shipping_db` (user `shipping_service`) |
| API docs | <http://localhost:8084/swagger-ui.html> |
| Health | <http://localhost:8084/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/shipping-service
../../mvnw spring-boot:run
```

## Package layout

```
io.github.ucankucuk.saga.shipping
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
