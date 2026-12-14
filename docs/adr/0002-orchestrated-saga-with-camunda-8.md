# ADR-0002: Orchestrated saga with Camunda 8

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

A checkout changes data owned by several services (order, customer, inventory, payment, shipping),
each with its own database. A distributed ACID transaction (two-phase commit / XA) would couple the
services at runtime, hold locks across the network and is not supported by Kafka or REST APIs.

The **Saga pattern** splits the business transaction into a sequence of local transactions. When a
step fails, the steps that already completed are undone by **compensating transactions**. A saga
can be coordinated in two ways:

- **Choreography:** each service listens to events and decides what to do next. There is no central
  coordinator, but the overall flow is implicit and hard to follow, change and monitor.
- **Orchestration:** a central orchestrator tells each participant what to do and keeps the saga
  state. The flow is explicit and visible in one place.

## Decision

Implement the checkout as an **orchestrated saga** modelled in **BPMN** and executed by
**Camunda 8 (Zeebe)**.

- The BPMN model is the single, executable description of the checkout, including compensation,
  timeouts and retries.
- Zeebe persists the state of every saga instance, so a crash of any service (or of the
  orchestrator itself) does not lose progress.
- Participants do their work in **job workers** (see ADR-0007).
- Operate shows every running and completed instance, which makes failures diagnosable.

Choreography is still used where it fits: notifications react to domain events published through
Kafka (phase 5). Having both styles in one code base makes the trade-offs visible.

## Consequences

- The process model is versioned and deployed like code; it needs tests (Camunda Process Test).
- The orchestrator becomes a critical infrastructure component; Zeebe is built for horizontal
  scaling and replication, which mitigates this in production.
- Participants must be **idempotent**: Zeebe guarantees at-least-once job delivery.
- Intermediate states (for example `PENDING`) are visible to users: the system is eventually
  consistent by design.

## Alternatives considered

- **Choreography only:** no central coordinator, but cyclic event dependencies and an implicit flow.
- **Hand-written orchestrator** (state machine in a database): full control, but retries, timers,
  versioning and monitoring would have to be built from scratch.
- **Temporal:** a strong code-first alternative; Camunda was chosen for the visual BPMN model, which
  helps business and engineering discuss the same artifact, and for Operate.
- **Camunda 7:** embedded engine on a relational database; Camunda 8 is the actively developed
  platform and is designed for distributed systems.
