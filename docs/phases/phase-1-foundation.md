# Phase 1: Foundation

**Goal:** a repository in which every later phase can focus on saga logic instead of setup. At the
end of this phase all services start, connect to their own database, pass the quality gates and run
in CI, and the local infrastructure (Camunda 8, PostgreSQL, Kafka) starts with one command.

Each step below says **what** was done, **why**, and **how to try it yourself**.

---

## Step 1: Vision, roadmap and repository standards

**What:** `docs/vision.md`, `docs/project-plan.md`, `README.md`, `CONTRIBUTING.md`,
`CODE_OF_CONDUCT.md`, `SECURITY.md`, `CHANGELOG.md`, issue and PR templates, `CODEOWNERS`,
`.editorconfig`, `.gitattributes`.

**Why:** a project that others can read and contribute to needs written rules. The PR template makes
every pull request answer the same questions (what, why, how to test). `.editorconfig` and
`.gitattributes` prevent "whitespace-only" diffs between operating systems and IDEs.
[Keep a Changelog](https://keepachangelog.com/) and [Conventional Commits](https://www.conventionalcommits.org/)
make the history readable by humans and by tools (for example, automated release notes later).

**Try it:** run `git log --oneline` and notice that every commit starts with a type
(`feat`, `build`, `docs`...).

## Step 2: Maven multi-module build

**What:** a root `pom.xml` (aggregator and parent), the Maven Wrapper (`mvnw`), and the Maven
Enforcer plugin.

**Why:**

- **One parent POM** declares versions once (Spring Boot 4.2, Spring Cloud 2026.0, Camunda 8.10,
  springdoc, ArchUnit). Services list dependencies without versions, so they never drift apart.
- **Spring Boot's parent** brings dependency management for hundreds of libraries that are tested
  together.
- **The wrapper** downloads the exact Maven version the project expects. Nobody needs Maven
  installed, and CI uses the same version as your laptop.
- **The Enforcer** fails fast with a clear message if someone builds with an older JDK, instead of
  an obscure compiler error.

**Try it:**

```bash
./mvnw -v                     # downloads Maven 3.9.11 on the first run
./mvnw verify                 # builds and tests all modules
./mvnw -pl services/order-service -am verify   # one service and what it depends on
```

## Step 3: Service skeletons with a hexagonal layout

**What:** eight Spring Boot applications under `services/`. Every domain service has:

- `spring-boot-starter-webmvc`, `validation`, `actuator`, `data-jpa`, `flyway`, PostgreSQL driver,
  springdoc OpenAPI UI
- packages `domain`, `application`, `adapter.in`, `adapter.out`, `config`, each with a
  `package-info.java` that explains its purpose
- `application.yaml` with virtual threads enabled, Hibernate in `validate` mode and Actuator
  health probes
- a Flyway migration `V1__baseline.sql`
- two tests: a Spring context test against a real PostgreSQL started by **Testcontainers**, and an
  **ArchUnit** test that checks the package rules

**Why:**

- **Hexagonal architecture** ([ADR-0004](../adr/0004-hexagonal-architecture.md)) keeps business
  rules independent from Spring, JPA and Camunda. In phase 3 a Camunda job worker and a REST
  controller will call the same use case.
- **ArchUnit** turns that architecture into a failing test. Rules written in a wiki get ignored;
  rules in the build do not. The rules live in the shared `libs/architecture-rules` module so all
  services use the same definition.
- **Flyway** versions the schema like code. `ddl-auto: validate` makes Hibernate check that the
  entity model matches the migrated schema instead of silently changing tables.
- **Testcontainers** runs the tests against the same database engine as production. An in-memory H2
  would hide PostgreSQL-specific behavior (for example JSONB, locking, `SKIP LOCKED`, which the outbox
  will use).
- **Virtual threads** (Java 21+) let blocking code (JDBC, HTTP) scale without reactive programming.
- **Actuator health probes** (`/actuator/health/liveness`, `/readiness`) are what container
  platforms use to restart or route traffic to a service.

**Try it:**

```bash
make infra-up
cd services/order-service && ../../mvnw spring-boot:run
# in another terminal
curl localhost:8081/actuator/health
open http://localhost:8081/swagger-ui.html
```

Then try to break a rule: create a class in `domain` that imports `org.springframework.stereotype.Service`
and run `./mvnw -pl services/order-service verify`. The ArchUnit test fails and explains why.

## Step 4: Quality gates

**What:** Spotless (Palantir Java Format, POM sorting), Checkstyle, JaCoCo.

**Why:** code review should discuss design, not formatting.

- **Spotless** formats the code automatically. `./mvnw spotless:apply` fixes everything; the build
  only checks.
- **Checkstyle** catches what a formatter cannot fix: wildcard imports, naming, missing `default` in
  a `switch`, empty `catch` blocks. The configuration is in `config/checkstyle/checkstyle.xml`, and
  every rule is there for a reason.
- **JaCoCo** measures which lines the tests execute. The report is in
  `target/site/jacoco/index.html`. A minimum coverage threshold is introduced in phase 8 once there
  is real logic to cover.

**Try it:** add two blank lines and an unused import to any Java file and run `./mvnw verify`.
Then run `./mvnw spotless:apply` and build again.

## Step 5: Local infrastructure with Docker Compose

**What:** `infra/docker-compose/compose.yaml` with:

| Container | Purpose | URL |
|---|---|---|
| `saga-camunda` | Camunda 8 orchestration cluster: Zeebe engine, Operate, Tasklist, Admin | <http://localhost:8080> (demo / demo) |
| `saga-postgres` | PostgreSQL 18, one database and role per service | `localhost:5432` |
| `saga-kafka` | Kafka 4.4 in KRaft mode | `localhost:9092` |
| `saga-kafka-ui` | Web UI for topics and messages | <http://localhost:8090> |

**Why:**

- **Camunda 8 self-managed** ([ADR-0006](../adr/0006-local-runtime-with-docker-compose.md)): since
  version 8.8 Zeebe, Operate and Tasklist run as one "orchestration cluster" application. Zeebe is the
  workflow engine that will run the saga; Operate is where you will watch saga instances, see
  incidents and retry failed jobs. Port `26500` is the gRPC endpoint job workers connect to, `8080` is
  the REST API and the web apps, `9600` exposes health and metrics.
- **One database per service** ([ADR-0003](../adr/0003-database-per-service.md)): the init script
  `postgres/init/01-create-service-databases.sh` creates `order_db` owned by `order_service`, and so
  on. A service's credentials cannot open another service's database. `wal_level=logical` is already
  set for Debezium in phase 5.
- **Kafka in KRaft mode:** Kafka no longer needs ZooKeeper. Two listeners are configured because
  containers reach the broker as `kafka:29092` while applications on your host use `localhost:9092`.
  Automatic topic creation is disabled so that topics are created on purpose.
- **Pinned image versions** make the environment reproducible; Dependabot proposes updates.

**Try it:**

```bash
make infra-up        # starts everything and waits until all containers are healthy
make infra-ps
curl -u demo:demo localhost:8080/v2/topology      # Zeebe cluster topology
docker exec -it saga-postgres psql -U postgres -c '\l'
make infra-down      # stop (data is kept)
make infra-reset     # stop and delete all data
```

Log in to <http://localhost:8080/operate> with `demo` / `demo`. It is empty for now; the first
process instances appear in phase 3.

## Step 6: Continuous integration and dependency updates

**What:** `.github/workflows/ci.yml`, `.github/workflows/pr-title.yml`, `.github/dependabot.yml`.

**Why:**

- **CI** runs `./mvnw verify` on every push and pull request with JDK 25. Because GitHub runners
  have Docker, the Testcontainers tests run there exactly as they do locally. Test and coverage
  reports are uploaded as build artifacts. A second job validates the compose file.
- **PR title check:** with squash merges the PR title becomes the commit on `main`, so it must
  follow Conventional Commits too.
- **Dependabot** opens grouped pull requests for Maven dependencies, GitHub Actions and Docker
  images every week, so security fixes are not missed.

## Step 7: Architecture decision records and diagrams

**What:** seven ADRs in `docs/adr` and C4 diagrams in `docs/architecture/overview.md`.

**Why:** the most valuable knowledge in a code base is *why* it looks the way it does. ADRs capture
the decision, its context and the rejected alternatives at the moment the decision is made. C4
diagrams give readers a map at the right level of detail; Mermaid keeps them in text so they are
versioned and reviewed like code.

---

## What you should understand after this phase

- Why microservices lose the single ACID transaction, and why the saga pattern is needed
  ([vision](../vision.md)).
- How the repository is structured and how one service is built, tested and started on its own.
- What each container in the local stack is for, and where you will observe the saga.
- Which quality gates protect `main` and how to fix their findings.

## Next: Phase 2

Domain models (Order, StockItem, Payment, Shipment, Customer, Product), REST APIs with OpenAPI and
RFC 9457 problem details, and the first real Flyway migrations.
