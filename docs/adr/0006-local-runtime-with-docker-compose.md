# ADR-0006: Self-managed Camunda 8 and infrastructure with Docker Compose

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

The project should run on a developer laptop without cloud accounts, and the reader should learn how
Camunda 8 is operated, not only how it is used.

## Decision

- Run the infrastructure with **Docker Compose** from `infra/docker-compose`.
- Use the **self-managed Camunda 8.10 orchestration cluster** image (`camunda/camunda`), which
  bundles Zeebe, Operate, Tasklist and Admin in one container. Its secondary storage (used by Operate
  and Tasklist) is an embedded **H2** database, as in Camunda's own lightweight distribution.
  Authentication is basic auth with a `demo` user; the APIs are unprotected locally and get secured
  in phase 6.
- Add PostgreSQL (ADR-0003), single-node **Kafka in KRaft mode** and Kafka UI.
- Further components are added by the phase that needs them: Debezium (5), Keycloak (6),
  OpenTelemetry Collector, Prometheus, Grafana, Tempo and Loki (7).
- Image versions are pinned in `compose.yaml`, so Dependabot can update them.
- Services run on the host (from the IDE or with `spring-boot:run`) during development.

## Consequences

- `make infra-up` starts everything needed for development in about a minute.
- H2 secondary storage is not meant for production; production setups use Elasticsearch,
  OpenSearch or a supported relational database.

## Alternatives considered

- **Camunda SaaS:** no local operations to learn and requires an account.
- **Kubernetes (kind + Helm):** closest to production, but heavier to run and to learn at the start.
- **Elasticsearch as secondary storage:** the classic setup, but needs considerably more memory.
