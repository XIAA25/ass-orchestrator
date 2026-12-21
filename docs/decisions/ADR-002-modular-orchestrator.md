# ADR-002 — One orchestrator made of extractable modules

- Status: Accepted
- Date: 2026-12-21

## Context

The system is too small for microservices: one host, a few dozen users, one arcade. But Guillaume
wants the same approach as the reference project. Each capability is its own module. A module that grows too
big can become its own microservice without rewriting its callers.

**KNOWN** precedent in the reference project: a capability that first ran in-process was later
extracted into its own service. Its port stayed in core, and a new adapter module implemented that
port over HTTP. Callers did not change.

## Decision

A single Spring Boot deployable, `ass-orchestrator`, made of these Maven modules (DECIDED list; `asso-security` added 2026-12-21):

| Module | Role |
|--------|------|
| `asso-application` | Spring Boot entry point, wiring, Flyway migrations, integration tests |
| `asso-core` | Domain records, exceptions, ports, facades, cross-cutting services (users, settings) |
| `asso-repository` | JPA entities, Spring Data repositories, implementations of the persistence ports |
| `asso-rest` | REST controllers, DTOs, DTO mappers, exception handlers |
| `asso-security` | HTTP security: filter chain, tokens, cookies, password hashing (added 2026-12-21) |
| `asso-queue` | Queue feature: implements the queue facade |
| `asso-gacha` | Gacha feature: implements the gacha facade |
| `asso-dinner` | Dinner feature: implements the dinner facade |
| `asso-achievements` | Achievements feature: implements the achievements facade |

Feature modules depend on `asso-core` only. Callers (`asso-rest`, other features) use a feature only
through a **facade interface declared in `asso-core`**. See
[architecture](../architecture.md) for the full rules.

## Alternatives considered

1. **All business logic in `asso-core`, feature modules as thin adapters.** This is the most literal
   copy of the reference project (its business services live in its core module). Rejected: the feature modules
   would be nearly empty, and extracting a feature would mean digging its logic out of core.
2. **Feature modules call each other directly.** Simpler at first. Rejected: it creates a dependency
   web, and extracting one feature would break the others.
3. **Separate services now.** Rejected by Guillaume: too small. Network, deployment and consistency
   costs with no benefit.

## Consequences

- A feature extraction means: create `asso-<feature>-integration` that implements the same facade
  over HTTP, move the module into its own service, and move its tables. `asso-rest` does not change.
- Rule needed beyond the reference project: a feature module never reads another feature's tables. This keeps
  extraction possible. See [architecture → data ownership](../architecture.md#data-ownership).
- Cost: more interfaces than a plain layered app. That is accepted as the price of the boundary.
- **Security module (DECIDED 2026-12-21):** a ninth module, `asso-security`, holds HTTP security
  (filter chain, token issuing and validation, cookies, password hashing), like the reference project's
  dedicated security module.
