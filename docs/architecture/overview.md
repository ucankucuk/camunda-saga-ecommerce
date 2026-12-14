# Architecture Overview

The diagrams follow the [C4 model](https://c4model.com/): system context (level 1) and containers
(level 2). Component diagrams for each service are added when the services get their domain logic
(phase 2). Diagrams are written in Mermaid so that GitHub renders them and they are reviewed like
code.

## Level 1: System context

```mermaid
C4Context
    title System context: Saga E-Commerce

    Person(customer, "Customer", "Browses products and places orders")
    Person(operator, "Operations engineer", "Monitors and repairs checkouts")

    System(shop, "Saga E-Commerce", "Takes orders and coordinates stock, payment and shipping consistently")

    System_Ext(psp, "Payment provider", "Simulated card authorization and refunds")
    System_Ext(carrier, "Shipping carrier", "Simulated shipment booking")
    System_Ext(mail, "Mail / SMS gateway", "Simulated customer notifications")

    Rel(customer, shop, "Places orders", "HTTPS/JSON")
    Rel(operator, shop, "Inspects saga instances, resolves incidents", "Camunda Operate")
    Rel(shop, psp, "Authorizes and refunds payments")
    Rel(shop, carrier, "Books and cancels shipments")
    Rel(shop, mail, "Sends notifications")
```

## Level 2: Containers

```mermaid
flowchart TB
    client([Client / Customer])

    subgraph edge[Edge]
        gw[api-gateway<br/>Spring Cloud Gateway :8000]
    end

    subgraph services[Services]
        order[order-service :8081<br/>owns checkout BPMN]
        customer[customer-service :8087<br/>gRPC :9087]
        catalog[catalog-service :8088<br/>gRPC :9088]
        inventory[inventory-service :8082]
        payment[payment-service :8083]
        shipping[shipping-service :8084]
        notification[notification-service :8085]
    end

    subgraph camunda[Camunda 8]
        zeebe[(Zeebe engine<br/>gRPC :26500 / REST :8080)]
        operate[Operate / Tasklist]
    end

    subgraph data[Data]
        pg[(PostgreSQL<br/>one database per service)]
        kafka[(Kafka)]
    end

    client --> gw
    gw --> order & customer & catalog & inventory & payment & shipping
    order -- gRPC queries --> customer & catalog

    order -- deploys process,<br/>starts instances --> zeebe
    order & customer & inventory & payment & shipping -- job workers --> zeebe
    operate --- zeebe

    order & customer & catalog & inventory & payment & shipping & notification --> pg
    order & inventory & payment & shipping -. domain events<br/>(outbox + CDC, phase 5) .-> kafka
    kafka -. consumes .-> notification
```

## Communication styles

| Interaction | Style | Technology |
|---|---|---|
| Client to services | Synchronous request/response | REST/JSON through the API gateway |
| Service to service queries | Synchronous RPC | gRPC + Protocol Buffers (`libs/grpc-contracts`) |
| Saga steps and compensations | Orchestration, asynchronous jobs | Zeebe job workers (gRPC) |
| Domain events to interested services | Choreography, publish/subscribe | Kafka, transactional outbox, Debezium |
| Service data | Private to each service | PostgreSQL database per service |

## Checkout saga (target)

| Step | Participant | Action | Compensation |
|---|---|---|---|
| 1 | customer-service | Validate customer and credit limit | (none, read only) |
| 2 | inventory-service | Reserve stock | Release stock |
| 3 | payment-service | Authorize payment | Refund / void payment |
| 4 | shipping-service | Schedule shipment | Cancel shipment |
| 5 | order-service | Confirm order | Cancel order |

The decisions behind this design are recorded in the [ADRs](../adr/README.md).
