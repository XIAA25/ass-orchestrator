# ADR-005 — Java 21 / Spring Boot / Flyway with the reference project conventions

- Status: Accepted
- Date: 2026-12-21

## Context

Guillaume wants code he can own. The reference project already has a written, enforced set of conventions
(agent instructions, a Java implementation contract and review guidelines) that he works with daily. Reusing
them means there is one way of writing Java across his projects.

## Decision

- Java 21, Spring Boot (same major/minor line as the reference project at the time of setup; reference project:
  4.1.x), Maven multi-module with the Maven wrapper.
- Flyway for all schema changes.
- Lombok for JPA entities. `@RecordBuilder` records for domain objects and DTOs.
- Spotless with Palantir Java Format (120 columns). No `var`.
- The reference project rules, adapted, are in [`../java-contract.md`](../java-contract.md).
  That document lists what was kept, translated (SQL Server → PostgreSQL), added and dropped, and why.

## Alternatives considered

- **Java 25 (LTS).** The reference project is pinned to 21 because of a runtime agent it uses. This project has
  no such constraint. Staying on 21 keeps the two projects identical. Moving to 25 later is cheap.
  Kept at 21 for now (can be revisited).

## Consequences

- Most reference project rules are kept as they are, for consistency. Two deliberate deviations (decided
  2026-12-21): identity invariants such as usernames may have a `UNIQUE` constraint, and migrations
  are not split into separate PRs. The contract's provenance table lists every deviation.
