# customer-service

Manages customer profiles, addresses and credit limits.

| | |
|---|---|
| HTTP port | `8087` |
| gRPC port | `9087` (`saga.customer.v1.CustomerService`, health, reflection) |
| Database | `customer_db` (user `customer_service`) |
| API docs | <http://localhost:8087/swagger-ui.html> |
| Health | <http://localhost:8087/actuator/health> |

## Run

Start the shared infrastructure first (from the repository root): `make infra-up`.

```bash
cd services/customer-service
../../mvnw spring-boot:run
```

## Package layout

```
io.github.ucankucuk.saga.customer
├── domain        # aggregates, value objects, domain events (plain Java)
├── application   # use cases and ports
├── adapter
│   ├── in        # REST controllers, gRPC services, Camunda job workers, consumers
│   └── out       # persistence, messaging, external clients
└── config        # Spring wiring
```

The layout is enforced by `ArchitectureTest` (see ADR-0004).
