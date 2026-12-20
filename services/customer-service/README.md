# customer-service

Manages customer profiles, shipping addresses and credit limits. Built on the template of
[catalog-service](../catalog-service/README.md); the step guide is
[docs/phases/phase-2-step-2-customer.md](../../docs/phases/phase-2-step-2-customer.md).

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

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `POST` | `/api/customers` | `201` + `Location` | `400` invalid input, `409` email already registered |
| `GET` | `/api/customers/{id}` | `200` | `400`, `404` |
| `POST` | `/api/customers/{id}/block` | `200` | `404` |
| `POST` | `/api/customers/{id}/unblock` | `200` | `404` |
| gRPC | `CustomerService/GetCustomer` | customer | `NOT_FOUND`, `INVALID_ARGUMENT` |

```bash
curl -i -X POST localhost:8087/api/customers -H 'Content-Type: application/json' -d '{
  "fullName": "Ada Lovelace", "email": "ada@example.com",
  "shippingAddress": {"recipient": "Ada Lovelace", "street": "Bagdat Cd. 1", "city": "Istanbul",
                      "postalCode": "34710", "countryCode": "TR"},
  "creditLimit": {"amount": "5000", "currency": "TRY"}}'
curl -i -X POST localhost:8087/api/customers/<id>/block
grpcurl -plaintext -d '{"customer_id":"<id>"}' localhost:9087 saga.customer.v1.CustomerService/GetCustomer
```

## Code map

```
io.github.ucankucuk.saga.customer
├── domain
│   ├── Customer                              aggregate root: register(), restore(), block(), unblock(), ...
│   ├── CustomerId                            strongly typed id
│   ├── CustomerStatus                        ACTIVE | BLOCKED
│   ├── EmailAddress                          value object that normalizes to lower case
│   ├── PostalAddress                         multi-field value object, ISO country code
│   └── Money                                 own copy, no shared kernel between services
├── application
│   ├── port/in/RegisterCustomerUseCase       command record nested in the port
│   ├── port/in/ChangeCustomerStatusUseCase   block / unblock
│   ├── port/in/FindCustomerQuery
│   ├── port/out/CustomerRepository
│   ├── CustomerService                       load, change, save
│   └── CustomerNotFoundException, DuplicateEmailException
├── adapter
│   ├── in/web                                controller, DTOs with toDomain()/from(), problem details
│   ├── in/grpc/CustomerGrpcService           NOT_FOUND / INVALID_ARGUMENT, enum mapping
│   └── out/persistence                       JPA entity with @Embeddable address, mapping adapter
└── config
```

## Tests

| Test | Kind |
|---|---|
| `domain/*Test` | Unit tests, no Spring |
| `adapter/out/persistence/CustomerPersistenceAdapterTests` | Spring Boot + PostgreSQL (Testcontainers) |
| `adapter/in/web/CustomerApiTests` | Full HTTP round trip on a random port |
| `adapter/in/grpc/CustomerGrpcServiceTests` | Real gRPC channel on a random port |
| `ArchitectureTest` | Hexagonal rules (ArchUnit) |
