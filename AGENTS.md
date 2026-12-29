# ass-orchestrator

## Instruction priority

Follow explicit user instructions first, then this AGENTS.md, then relevant skills and global
defaults. Keep non-conflicting rules and platform/tool constraints.

Backend of **the ASS** (Arcade Scheduling System), the home arcade queue that succeeds Queueing-System-v3. One Spring Boot deployable made of
Maven modules (`asso-application`, `asso-core`, `asso-repository`, `asso-rest`, `asso-security`, `asso-queue`,
`asso-discord`, `asso-picturesearch`, `asso-gacha`, `asso-dinner`, `asso-achievements`). Any feature module can later become its own
microservice. Root package `com.ass`. PostgreSQL + Flyway.

## Ownership first

This project exists because v2 was vibe coded and its owner could not maintain it. Every change must
be explainable line by line. Propose the approach before implementing non-trivial work. Work in small,
independently testable increments. Do not build on anything marked OPEN, PROPOSED or ASSUMED without
confirming it first.

## Required references by task

- Before designing, changing or reviewing Java code, SQL/Flyway migrations, or Maven/module
  dependencies, read the [Java implementation and review contract](docs/java-contract.md). It owns
  layer and dependency rules, endpoint security, transactions, concurrency, migrations, mappers,
  injection, records and entities, and the final self-review.
- Before changing module boundaries, facades, ports or data ownership, read the
  [backend architecture](docs/architecture.md) and update it in the same change.
- Technical decisions and their reasons: [`docs/decisions/`](docs/decisions/).
- Product specs, glossary and open questions live in the workspace root (`../docs/`, when this
  repository is checked out inside the `arcade-scheduling-system` workspace). Before implementing a
  feature, read its spec in `../docs/product/` and its rows in `../docs/open-questions.md`. Use the
  glossary terms (`../docs/glossary.md`) in code.

Load every reference relevant to the change. For documentation-only changes, check affected content,
links and `git diff --check`.

## Use JDK 21

Verify `java -version` and `./mvnw -version` before running Maven.

## Running tests

- Full suite: `./mvnw test` (Testcontainers: Docker must be running)
- One module and its reactor dependencies: `./mvnw test -pl <module> -am`
- One test class: `./mvnw test -pl <module> -am -Dtest=<ClassName> -Dsurefire.failIfNoSpecifiedTests=false`.
  Confirm the class actually ran; upstream modules without that class are not coverage.

## Java formatting

- Explicit types for locals and enhanced-for variables. Do not introduce `var`.
- Run `./mvnw spotless:apply` after changing Java. Keep unrelated formatting out of the diff.
  `./mvnw spotless:check` must pass before a change is ready.

## JPA entity mappings

Keep JPA entity annotations declarative. No Hibernate `@Formula`. SQL goes in Spring Data repository
queries or Flyway migrations.

## Mandatory pre-change consistency pass

- Read the instructions and docs for the affected area, then the closest existing implementations
  and their tests (at least two when available). Prefer established repository patterns over generic
  framework conventions.
- Trace the complete owning path (controller → DTO mapper → facade/service → port → repository
  implementation → entity mapper → migration → wiring) before choosing where code belongs.
- Use `rg` to find existing abstractions, naming, injection style, test patterns and every call site
  of what you change. Extend the established path instead of creating a parallel shortcut.
- Write down the states, transitions, actions and failure outcomes of a new workflow before coding
  it. Add nothing speculative.
- For an API consumed by `ass-dashboard`, compare backend DTOs and state transitions with the
  dashboard's types and usage before considering either side complete.
