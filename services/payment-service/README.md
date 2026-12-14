# payment-service

Authorizes and refunds payments.

| | |
|---|---|
| Port | `8083` |
| Database | `payment_db` (user `payment_service`) |
| API docs | <http://localhost:8083/swagger-ui.html> |
| Health | <http://localhost:8083/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/payment-service
../../mvnw spring-boot:run
```

## Package layout

```
io.github.ucankucuk.saga.payment
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
