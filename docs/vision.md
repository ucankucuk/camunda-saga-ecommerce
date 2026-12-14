# Vision and Goals

## Why this project exists

Splitting a monolith into microservices removes the single database, and with it the single ACID
transaction that used to keep data consistent. A checkout that touches orders, stock, payments and
shipments now spans four databases owned by four services. Distributed transactions (2PC/XA) are
not an option: they couple services at runtime, hold locks across the network and are not supported
by most modern infrastructure (Kafka, cloud databases, REST APIs).

This project shows, with running code, how to keep such a system **consistent** anyway, and which
supporting patterns turn the idea into something that survives crashes, retries, duplicate messages
and partial failures.

## What we want to demonstrate

1. **Saga pattern, orchestrated.** A long-running business transaction is split into local
   transactions. Each step has a compensating action. A central orchestrator, Camunda 8, drives
   the steps, persists the saga state and runs compensations when something fails.
2. **Eventual consistency, made explicit.** Intermediate states (`PENDING`, `RESERVED`,
   `CANCELLED`) are part of the domain model, not hidden.
3. **Reliable messaging.** Writing to the database and publishing an event must be atomic
   (transactional outbox + CDC), and consuming must be idempotent (inbox).
4. **Orchestration vs. choreography.** The checkout is orchestrated; notifications are choreographed
   through Kafka events, so both styles can be compared in one codebase.
5. **Production-grade engineering.** Clean service architecture, automated quality gates,
   observability, security and a test pyramid that includes the saga itself.

## Non-goals

- A complete shop front end or a real payment provider integration (external systems are simulated).
- Production deployment on Kubernetes (the stack runs locally with Docker Compose; images are
  built so that deployment elsewhere is possible).
- Maximum performance tuning.

## Success criteria

- A checkout started through the API gateway either completes or is fully compensated, and the
  final state of every service agrees with the final state of the saga.
- Every failure scenario (out of stock, payment declined, shipping unavailable, service crash,
  duplicate message, timeout) is reproducible and covered by an automated test.
- A single trace in Grafana shows the whole checkout across all services; the matching process
  instance is visible in Operate.
- A new contributor can clone the repository and run the whole system with a few documented
  commands.

See [project-plan.md](project-plan.md) for the phased roadmap and [adr](adr) for the architecture
decisions.
