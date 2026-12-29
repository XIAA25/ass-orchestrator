# Backend Architecture — ass-orchestrator

> Recorded: 2026-12-21 · Status: implemented so far: `asso-core`, `asso-repository`, `asso-security`, `asso-rest`, `asso-application`, `asso-queue` (activities, the fair queue, pause, courtesy cooldown, admin queue actions, sessions and the board read by the dashboard, behind `QueueFacade`), `asso-discord`, `asso-picturesearch`, `asso-dinner` (the dinner poll and its restaurants, behind `DinnerFacade`), `asso-achievements` (the rules the admin writes, unlocking and paying them, prestiging, and the player's own page, behind `AchievementFacade`), and `asso-gacha` (the rarities and the items, pulling, the players' collections, creating items from waiting creations, what the admin gives players, pictures from the web to choose from, and what players see of each other's items, behind `GachaFacade`). Core services so far: users, branding (`BrandingService`, the `branding` table), images (`ImageService`, the `image` table, ADR-004; `/api/images` serves only the logo, an item's image has its own address that checks who asks), the currency (`CurrencyService`, the `currency_transaction` table), the rules every leaderboard shares (`LeaderboardRanker`; each feature module brings its own numbers) and the meta-game switch (`MetaGameService`). The admin's backup is a port too (`DatabaseExporter`), implemented in `asso-repository` by running `pg_dump`, which the Docker image installs: its version must not be older than the database's. The other feature modules are added with their step. Decisions: [ADR-002](./decisions/ADR-002-modular-orchestrator.md), [ADR-003](./decisions/ADR-003-postgresql.md), [ADR-004](./decisions/ADR-004-images-in-database.md), [ADR-005](./decisions/ADR-005-reference-conventions.md)

Update this document **in the same change** whenever module boundaries, facades, ports, data
ownership or dependency rules change. The same applies to the diagrams.

## Runtime view

```mermaid
flowchart LR
    PHONE[Players' phones / host screen] --> DASH[ass-dashboard]
    DASH -->|HTTP API + real-time channel| ORCH[ass-orchestrator]
    ORCH --> DB[(PostgreSQL<br/>data + images)]
    ORCH -.->|optional| DISCORD[Discord API]
    ORCH -.->|optional| SEARXNG[SearXNG] -.-> ENGINES[Search engines]
    ORCH -.->|suggested pictures| SITES[Any website]
```

The dashboard, the orchestrator, the database and SearXNG are started by `docker-compose.yml` at the workspace root.

## Module view

Hexagonal (ports and adapters), as in the reference project. `asso-core` is the centre.

```mermaid
flowchart TB
    APP[asso-application<br/>entry point · wiring · Flyway · integration tests]
    REST[asso-rest<br/>controllers · DTOs · DTO mappers · exception handling]
    SEC[asso-security<br/>filter chain · tokens · cookies · password hashing]
    CORE[asso-core<br/>domain records · exceptions · facades · ports · core services]
    REPO[asso-repository<br/>JPA entities · repositories · persistence port impls]
    Q[asso-queue]
    G[asso-gacha]
    D[asso-dinner]
    A[asso-achievements]
    DC[asso-discord<br/>outbound adapter: Discord bot]
    PS[asso-picturesearch<br/>outbound adapter: SearXNG]

    APP --> REST & SEC & REPO & Q & G & D & A & DC & PS
    REST --> CORE
    SEC --> CORE
    REPO --> CORE
    Q --> CORE
    G --> CORE
    D --> CORE
    A --> CORE
    DC --> CORE
    PS --> CORE
```

An arrow means a Maven dependency. **Only `asso-application` depends on the adapter and feature
modules**, so that it can wire them together at runtime.

### Allowed Maven dependencies

| Module | May depend on | Must not depend on |
|--------|---------------|--------------------|
| `asso-core` | — (Spring, Lombok, RecordBuilder only) | any other `asso-*` module |
| `asso-repository` | `asso-core` | `asso-rest`, `asso-security`, feature modules |
| `asso-rest` | `asso-core` | `asso-repository`, `asso-security`, feature modules |
| `asso-security` | `asso-core` | `asso-rest`, `asso-repository`, feature modules |
| `asso-queue`, `asso-gacha`, `asso-dinner`, `asso-achievements` | `asso-core` | each other, `asso-rest`, `asso-repository` |
| `asso-discord`, `asso-picturesearch` | `asso-core` | any other `asso-*` module |
| `asso-application` | all modules | — |

Maven enforces this: a module cannot import from a module it does not depend on. Do not "fix" a
compile error by adding a forbidden dependency.

## What lives where

| Module | Contents |
|--------|----------|
| `asso-core` | Domain records (`@RecordBuilder`), grouped per feature (`domain/queue`, `domain/gacha`, …). **All** exception classes. Feature **facades**. Persistence ports (`*CoreRepository`) and outbound ports (for example a Discord notifier). Domain events. Cross-cutting services: users, settings, images. |
| `asso-repository` | JPA entities (extending `BaseEntity`), Spring Data repositories, `*EntityMapper`, `*RepositoryImpl` implementing the `*CoreRepository` ports. No business logic. |
| `asso-rest` | `*Controller`, `*Dto`, `*DtoMapper`, `@ControllerAdvice` exception handling. No business services. |
| `asso-security` | Spring Security filter chain, authentication token issuing and validation, auth cookies, the password encoder bean. Implements security ports declared in `asso-core` (as in the reference project). The login controller in `asso-rest` uses those ports, never this module directly. |
| `asso-<feature>` | The feature's business logic: the facade implementation (`*FacadeImpl`), internal services, state machines, schedulers that belong to the feature (for example turn-offer timeouts in `asso-queue`). |
| `asso-discord` | The outbound adapter for Discord: implements the `DiscordMessenger` port and turns events into direct messages. No queue rules. |
| `asso-picturesearch` | The outbound adapter for pictures from the web: implements the `PictureSearch` port with SearXNG, and downloads what it found. The addresses come from strangers' pages, so `PublicAddressChecker` refuses any that lead into the arcade's own network, also after a redirect. No gacha rules: `PictureSuggestionService` in `asso-gacha` hands out random ids instead of addresses, and keeps the last 5,000 in memory. |
| `asso-application` | `App` (the `@SpringBootApplication`), application configuration and profiles, `db/migration/*.sql`, `AbstractIntegrationTest` and integration tests. |

## Feature facades

This is how the reference project's "feature module implements a core port" rule is applied to business
features.

```
asso-core     : interface GachaFacade              ← declared here (the contract)
asso-gacha    : class GachaFacadeImpl implements GachaFacade   ← business logic
asso-rest     : GachaController uses GachaFacade  ← knows only the interface
```

- A facade's parameters and return types are **domain records or exceptions from `asso-core`**. A
  feature module never exposes its own types to callers.
- A feature module may keep internal types (helpers, calculators) that nobody else sees.
- Naming: `<Feature>Facade` (core) / `<Feature>FacadeImpl` (feature module). **DECIDED 2026-12-21**;
  the reference project has no exact equivalent. Its closest analogue is a core port that
  an HTTP adapter implemented once the capability was extracted.

### Extraction path (when a feature becomes a microservice)

1. Move `asso-gacha` into its own service, exposing an HTTP API.
2. Create `asso-gacha-integration` in the orchestrator: `HttpGachaFacade implements GachaFacade`.
3. Swap the dependency in `asso-application`.
4. Move the feature's tables (see data ownership) and replace domain events with messages or HTTP
   calls.

`asso-rest` and the other features do not change. This is the reason for the facade boundary.

## Cross-feature communication

Features never depend on each other's modules. They interact in one of two ways, both declared in
`asso-core`:

| Mechanism | Use when | Example |
|-----------|----------|---------|
| **Call another feature's facade** | The caller needs an answer or a guaranteed effect now | Banning a player (core) removes them from every queue (`QueueFacade`) |
| **Domain event** (record in `asso-core`, Spring `ApplicationEventPublisher`) | Notifying a fact that others may react to | `queue` publishes "cycle completed"; `achievements` reacts |

Rules:

- No circular calls. If feature A calls B's facade and B calls A's facade, redesign: use an event, or move the
  shared concept to `asso-core`.
- For every event listener, document the transaction phase (`@TransactionalEventListener(AFTER_COMMIT)`
  or synchronous) **and** what happens if the listener fails: is the reaction lost, retried or
  recomputable? (reference project rule: do not silently lose work.) Prefer reactions that can be recomputed
  from durable facts (see [achievements A-D9](../../docs/product/achievements.md#a-d9--progress-comes-from-the-recorded-plays)).
- **`TurnOffered`** (published by `QueueService` wherever free seats are offered; `asso-discord` sends "it's your turn"):
  `AFTER_COMMIT` and in the background, so Discord never holds the queue lock and a rolled-back turn is never
  announced. A failed message is **lost on purpose**: logged, not retried (it would announce a turn that is gone), and
  the board shows the turn anyway. Not published for a turn a player's own join got them.
- **`DinnerVotingStarted`** and **`DinnerOrderingOpened`** (published by `DinnerService`; `asso-discord` tells the players
  who are around, then the ones who voted): the same phase and the same loss on failure as `TurnOffered`.
- **`CyclesCompleted`** (published by `QueueService.savePlays`, the only way a play is stored, when at least one of the
  plays counted; `asso-achievements` checks those players): `AFTER_COMMIT` and in the background, so a check never holds
  the queue lock or breaks a "done". A failed check is logged and **made up for later**: it reads the recorded plays, so
  the player's next cycle, or the next start, finds the same ones. Everyone is checked once at startup, for a check the
  last shutdown cut off.
- **`FirstDinnerVoteCast`** (published by `DinnerService.vote` with the first vote of a poll; `asso-achievements` checks that
  player): the same phase as `CyclesCompleted`, and made up for in the same way: the poll remembers its first voter.
- **The currency belongs to core**: the queue, the achievements and the gacha write to it, and none depends on another.
  The queue pays a counted cycle in the transaction that stores the play, not through `CyclesCompleted`: a lost event
  would be a lost payment, because nothing pays it later. The
  balance is the sum of `currency_transaction`, exact to the hundredth (`BigDecimal`, never a floating-point number), whose rows are only added ([achievements A-D8](../../docs/product/achievements.md#a-d8--the-currency)).

## Data ownership

Rule added for extractability, and followed by every table. The reference project does not have it, because it never planned
to split its own tables:

- Each feature owns its tables, named with a feature prefix: `queue_*`, `gacha_*`, `dinner_*`,
  `achievement_*`.
- Core tables (users, settings, images, …) have no prefix.
- A feature's tables may have foreign keys to **core** tables (for example a user id). They never have
  foreign keys to another feature's tables. A cross-feature reference is a plain id column,
  validated through the owning facade.
- All tables are still accessed only through `asso-repository` (the reference project layering). A feature
  uses only its own `*CoreRepository` ports. It never calls another feature's ports.

## Concurrency

v2 kept all state in one in-memory object on a single-threaded async loop. That avoided most races by
accident. The orchestrator handles requests in parallel and keeps state in the database. Concurrent
requests (two phones accepting the same turn, double-spending currency on pulls, a timeout firing
while a player accepts) are a real correctness risk. The Java contract defines the
[locking rule](./java-contract.md#13-concurrency-and-state-machines).

**Queues: one lock for all queue changes** ([ADR-007](./decisions/ADR-007-single-queue-lock.md)). Every
transaction that changes queue state first takes a single PostgreSQL advisory lock, so queue changes run
one after another and each reads fully committed state. A lock per activity would not protect the rules
that span activities (a player holds at most one offer and plays on at most one activity; accepting an
offer while playing elsewhere switches activity). The queue rules, including the fair queue's placement on
join, are pure functions in `asso-queue`'s `QueueRules`, called by `QueueService` under that lock. The fair
queue's stored state (`queue_fairness_credit`, behind the `FairnessCreditCoreRepository` port) is changed
under the same lock. Each player's order of the activities (`queue_activity_order`) is written under it too, but is
only read to sort the board: seats are always offered in the order of the activities' names, the same for everyone.

**Dinner: one lock too**, with its own key (`DinnerCoreRepository.lockDinner()`), taken first by every change to the poll,
the restaurants and the dinner settings. A vote therefore never lands in a phase that is just ending, and a phase ends
once. It never waits for the queues. `DinnerDeadlineScheduler` ends a phase whose stored deadline has passed.

**Meta-game: one lock**, with its own key (`MetaGameCoreRepository.lockMetaGame()`), taken first by every change to
the achievements, the currency and the meta-game switch. Two checks of the same player therefore never unlock or pay
twice, and of two prestiges at the same moment the second finds a new run without unlocks and is refused. It never waits
for the queues or the dinner.

**The notice about new unlocks is read by polling** (`GET /api/achievements/unseen`, every 5 seconds from every open page), like
the board. `achievement_unlock.seen_at` says which ones the player closed; ids are given out under the meta-game lock, so
"seen up to this one" can't skip an unlock that is still being saved.

**Secret achievements are left out by the feature module**, not by the controller or the dashboard:
`AchievementProgressService` (a player's own page) and `LeaderboardService` (someone else's) return only a number for the
ones the viewer does not have, so the details never reach a DTO.

**Last seen** (`app_user.last_seen_at`, a core column): the token filter notes each authenticated request through
`UserService.recordSeen`, which writes at most once a minute. The dinner poll uses it to know who is around.

## Real-time updates: polling (DECIDED 2026-12-22)

The dashboard polls `GET /api/board` every 2 seconds. v2 pushed "something changed" to every browser with
Server-Sent Events; the ASS does not, because polling is simpler, recovers by itself after a network drop, and no
need for the push was found. If the delay or the load ever becomes a real problem at an event, SSE is the choice over WebSocket
(only the server has something to say, and the login cookie is sent automatically). Neither reaches a locked phone.

## Deployment

### Backend image (`ass-orchestrator/Dockerfile`) — target

Multi-stage build modelled on the reference project's, minus its cloud-specific parts:

1. Build stage: `maven:3.9-eclipse-temurin-21`, `mvn clean package -DskipTests`.
2. Runtime stage: `eclipse-temurin:21-jre` (pinned by digest), non-root user, copy
   `asso-application/target/*.jar`.
3. `ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]`.
4. Must build on both x86-64 and ARM64 hosts (goal G4).

### Workspace `docker-compose.yml` — target sketch (not final)

```yaml
services:
  db:          # postgres:<pinned major>, named volume, healthcheck
  orchestrator:
    build: ./ass-orchestrator
    depends_on: { db: { condition: service_healthy } }
    environment: # DB URL/credentials, BASE_URL, timezone, Discord token — from .env, never committed
  dashboard:
    build: ./ass-dashboard
    depends_on: [orchestrator]
```

Secrets (database password, Discord bot token) come from an uncommitted `.env` file.
