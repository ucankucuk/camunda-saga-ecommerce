# api-gateway

Single entry point for clients, built on Spring Cloud Gateway (reactive server). In phase 6 it
gets OAuth2 login with Keycloak, token relay and rate limiting.

| Path | Routed to |
|---|---|
| `/api/orders/**` | order-service (8081) |
| `/api/inventory/**` | inventory-service (8082) |
| `/api/payments/**` | payment-service (8083) |
| `/api/shipments/**` | shipping-service (8084) |
| `/api/customers/**` | customer-service (8087) |
| `/api/products/**` | catalog-service (8088) |

Port: `8000`. Route list: <http://localhost:8000/actuator/gateway/routes> (exposed for learning;
it will be secured in phase 6).

## Run

```bash
cd services/api-gateway
../../mvnw spring-boot:run
```
