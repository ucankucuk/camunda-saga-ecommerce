# ADR-0001: Record architecture decisions

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

The project is a learning and reference system. Readers need to understand not only *what* was
built but *why*, including the options that were rejected. Decisions made in chat or in pull
request comments get lost over time.

## Decision

Record every significant architecture decision as a short Markdown file in `docs/adr`, following
Michael Nygard's format (context, decision, consequences). Files are numbered sequentially and never
deleted; a decision that changes is marked *Superseded* and linked to its replacement.

## Consequences

- New contributors can read the history of the architecture in one place.
- Pull requests that change a decision must add or update an ADR (see `CONTRIBUTING.md`).
- Writing an ADR adds a small amount of work to each significant change.

## Alternatives considered

- **Wiki pages:** live outside the repository and drift from the code.
- **No formal record:** knowledge stays in people's heads and pull request threads.
