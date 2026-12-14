# ADR-0007: Job workers live in the participant services

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

In Camunda 8, service tasks of a BPMN process are executed by **job workers**: clients that
subscribe to a job type, do the work and complete (or fail) the job. We need to decide where the
workers and the process model live.

## Decision

- The **checkout BPMN model is owned and deployed by `order-service`**, because the order is the
  aggregate whose lifecycle the saga drives.
- Each participant implements the job workers for its own steps and compensations, for example
  `inventory-service` handles `inventory.reserve` and `inventory.release`. Workers are inbound
  adapters that call the service's use cases (ADR-0004).
- Job types follow `<service>.<action>`. Job variables carry only identifiers and the data the next
  step needs.
- Workers are idempotent: completing the same job twice must not reserve stock twice.

## Consequences

- No extra network hop: the orchestrator talks to participants through Zeebe, and participants
  do not need to expose "saga endpoints" over REST.
- Participants depend on the Camunda client library, isolated in their adapter layer.
- The process model and the workers form a contract (job types and variables) that needs tests.

## Alternatives considered

- **A separate orchestrator service** whose workers call the participants over REST: keeps
  participants free of Camunda, but adds a hop, a second failure mode and duplicated retries.
- **Connectors (REST connector) in the BPMN model:** low-code, but hides logic in the model and is
  harder to test.
