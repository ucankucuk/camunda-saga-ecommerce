# Contributing

Thanks for your interest in improving this project! This guide explains how to set up the project
and how changes are proposed and reviewed.

## Prerequisites

- JDK 25 (for example [Eclipse Temurin](https://adoptium.net/))
- Docker with Docker Compose v2
- GNU Make (optional, for the shortcuts in the `Makefile`)

Maven does not need to be installed: use the Maven Wrapper (`./mvnw`).

## Building and testing

```bash
./mvnw verify            # compile, format check, static checks, tests, coverage
./mvnw spotless:apply    # auto-format the code before committing
```

Integration tests use [Testcontainers](https://testcontainers.com/), so Docker must be running.

## Branches

- `main` is always releasable and protected.
- Create a branch per change: `feat/<topic>`, `fix/<topic>`, `docs/<topic>`, `chore/<topic>`.

## Commit messages

Commits follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<optional scope>): <short summary in imperative mood>

<optional body: what and why>
```

Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`,
`chore`, `revert`. Typical scopes are service names (`order`, `inventory`, `payment`, `shipping`,
`notification`, `customer`, `catalog`, `gateway`) or areas (`infra`, `saga`, `adr`).

Examples:

```
feat(order): add order aggregate with status transitions
fix(payment): make refund worker idempotent
ci: cache Maven dependencies
```

## Pull requests

1. Keep a pull request focused on one topic; split large work into several commits that each
   build on their own.
2. The PR title must also follow Conventional Commits (it is checked by CI).
3. Fill in every section of the pull request template.
4. CI must be green before a review is requested.
5. Significant design changes need an Architecture Decision Record in `docs/adr`
   (copy `docs/adr/template.md`).

## Code style

- Formatting is enforced by Spotless (Palantir Java Format). Run `./mvnw spotless:apply`.
- Checkstyle and ArchUnit rules run in `./mvnw verify`.
- Services follow the hexagonal layout described in [ADR-0004](docs/adr/0004-hexagonal-architecture.md).
