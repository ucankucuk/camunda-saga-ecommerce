# notification-service

Sends customer notifications in reaction to domain events.

| | |
|---|---|
| Port | `8085` |
| Database | `notification_db` (user `notification_service`) |
| API docs | <http://localhost:8085/swagger-ui.html> |
| Health | <http://localhost:8085/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/notification-service
../../mvnw spring-boot:run
```

## Package layout

```
io.github.ucankucuk.saga.notification
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
