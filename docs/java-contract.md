# Java Implementation and Review Contract — ass-orchestrator

> Recorded: 2026-12-21 · Adapted from the conventions of a reference project Guillaume maintains (called "the reference project" below).

Read this before designing, writing or reviewing Java code, SQL/Flyway migrations, or Maven/module
dependencies. These are project requirements. Rules marked **BLOCKER** fail a review.

The root Java package is **`com.ass`** (DECIDED 2026-12-21), used flat in every module, as in the reference
project.

The [provenance table](#provenance-what-changed-compared-to-the-reference-project) at the end lists which rules
are copied, translated, added or dropped compared to the reference project, and why.

---

## 1. Toolchain

- **JDK 21.** Verify `java -version` and `./mvnw -version` before building.
- Spring Boot: same line as the reference project at setup time (reference project: 4.1.x).
- Maven multi-module, always through the wrapper (`./mvnw`).
- Lombok (entities only), RecordBuilder (records), Spotless + Palantir Java Format at 120 columns.

### Commands

| Purpose | Command |
|---------|---------|
| Full build | `./mvnw clean install` |
| Full test suite | `./mvnw test` |
| One module and its reactor dependencies | `./mvnw test -pl <module> -am` |
| One test class | `./mvnw test -pl <module> -am -Dtest=<ClassName> -Dsurefire.failIfNoSpecifiedTests=false`. Confirm the class actually ran; upstream modules without that class are not coverage |
| Format | `./mvnw spotless:apply` |
| Format gate | `./mvnw spotless:check`. A Java change is not ready while this fails |

Integration tests use Testcontainers, so Docker must be running.

---

## 2. Architecture rules

The full module picture is in [architecture.md](./architecture.md). The enforceable parts:

### 2.1 Exceptions — BLOCKER

All exception classes live in `asso-core` under `com.ass.exceptions`. Never define exceptions in
another module.

### 2.2 Object layers — BLOCKER

| Module | Owns | Terminology |
|--------|------|-------------|
| `asso-repository` | JPA entities (`*Entity`) | Persistence |
| `asso-core` | Domain records | Business only: no REST or persistence words, no `@NotNull`/`@NotBlank` |
| `asso-rest` | DTOs (`*Dto`) | REST. Validation annotations allowed |

- Domain objects that cross a module boundary live in `asso-core`, named without REST suffixes.
- REST DTOs live in `asso-rest`. A `*DtoMapper` converts them to domain objects before the facade
  or service is called.
- Feature modules (`asso-queue`, …) **must not** define objects that other modules consume. Shared
  types go in `asso-core`.

### 2.3 Module dependencies — BLOCKER

- Feature modules depend on `asso-core` only. Never on `asso-rest`, `asso-repository` or another
  feature module.
- `asso-rest` depends on `asso-core` only. A controller that needs feature behaviour calls the
  feature's **facade** declared in `asso-core`.
- `asso-security` depends on `asso-core` only. It implements security ports declared in `asso-core`
  (token issuing and validation, auth cookies). `asso-rest` uses those ports, never `asso-security`.
- `asso-application` wires implementations at runtime.
- No business services in `asso-rest`. REST-side helper classes are only for HTTP-adapter concerns.

### 2.4 Feature boundaries (added for this project) — BLOCKER

- A feature is used only through its `<Feature>Facade` interface in `asso-core`, implemented by
  `<Feature>FacadeImpl` in the feature module.
- A feature uses only its own `*CoreRepository` ports and its own tables (`queue_*`, `gacha_*`,
  `dinner_*`, `achievement_*`).
- Cross-feature interaction: through a facade or a domain event, both declared in `asso-core`. No
  circular facade calls. See [architecture → cross-feature communication](./architecture.md#cross-feature-communication).

### 2.5 Architecture documentation

When a change alters module boundaries, facades, ports, adapter direction, data ownership or
dependency rules, update [architecture.md](./architecture.md) and its diagrams **in the same change**.

---

## 3. Package structure

| Module | Package | Contents |
|--------|---------|----------|
| `asso-core` | `com.ass.domain.<feature>` | Domain records |
| | `com.ass.domain.events` | Domain event records |
| | `com.ass.facades` | `<Feature>Facade` interfaces |
| | `com.ass.genericrepositories` | `*CoreRepository` persistence ports and outbound ports (reference project name kept) |
| | `com.ass.services` | Core services (users, settings, images) |
| | `com.ass.exceptions` | All exceptions |
| | `com.ass.config` | Core configuration |
| `asso-repository` | `com.ass.entities`, `com.ass.entitymappers`, `com.ass.repositories` | Entities, mappers, Spring Data repositories, `*RepositoryImpl` |
| `asso-rest` | `com.ass.controllers`, `com.ass.dto`, `com.ass.dtomappers`, `com.ass.config` | HTTP adapter |
| `asso-security` | `com.ass.security`, `com.ass.security.config` | Filter chain, token and cookie port implementations |
| `asso-<feature>` | `com.ass.<feature>` and sub-packages | `*FacadeImpl`, internal services, schedulers |
| `asso-application` | `com.ass` (`App`), `com.ass.config`; resources `db/migration`; tests `com.ass.integrationtests` | Wiring, migrations, integration tests |

---

## 4. Naming

### 4.1 Class naming — BLOCKER

| Component | Pattern | Module |
|-----------|---------|--------|
| Controller | `*Controller` | asso-rest |
| DTO | `*Dto` | asso-rest |
| DTO mapper | `*DtoMapper` | asso-rest |
| Core service | `*Service` | asso-core |
| Feature facade (interface) | `*Facade` | asso-core |
| Feature facade (implementation) | `*FacadeImpl` | feature module |
| Persistence port | `*CoreRepository` | asso-core |
| JPA entity | `*Entity` | asso-repository |
| Spring Data repository | `*Repository` | asso-repository |
| Port implementation | `*RepositoryImpl` | asso-repository |
| Entity mapper | `*EntityMapper` | asso-repository |
| Exception | `*Exception` | asso-core |
| REST paths | `/api/{resource}`; admin-only management under `/api/admin/{resource}` (e.g. `/api/admin/activities`) | asso-rest |

### 4.2 Naming rules

- Use the [glossary](../../docs/glossary.md) terms (activity, cycle, pull, creation, run, prestige …).
  A concept that is not in the glossary gets added there first.
- Name injected fields and constructor parameters after the collaborator's type in lower camel case
  (`gachaItemCoreRepository`, `activityDtoMapper`). No generic aliases (`service`, `mapper`,
  `repository`). When two collaborators share a type, add a role prefix.
- Name classes for their current responsibility. Rename when the responsibility changes. Update
  references, tests and docs, and search for stale names before finishing. Do not do unrelated
  repository-wide renames.
- **Words with a second meaning in Java:** the glossary term **session** (the evening) is named
  `ArcadeSession` / table `arcade_session` in code (DECIDED). Plain `Session` collides with
  `org.hibernate.Session` and `HttpSession`, and with the login session. A login is always called a
  **login session** in code and docs. Likewise, never use "cycle" for anything but a turn: say
  "circular dependency", not "dependency cycle".

---

## 5. Java style

- **No `var`.** Use explicit types for locals and enhanced-for variables whenever the type can be named.
- Normal imports. No fully-qualified type names inside method bodies unless there is a real name clash.
- Run `./mvnw spotless:apply`, keep unrelated formatting out of the diff, then `./mvnw spotless:check`.
- Comments explain non-obvious **why**: ownership rules, invariants, sizing choices. Never restate
  the code. Keep existing explanatory intent comments during refactors, and update their wording when
  behaviour expands.

---

## 6. Annotations and Spring conventions — BLOCKER

| Rule | Pattern |
|------|---------|
| Field injection | `@Autowired` on every injected field of a Spring bean |
| Domain records | `@RecordBuilder public record Foo(...) {}` in `asso-core/**/domain/` |
| DTOs | `@RecordBuilder public record FooDto(...) {}` in `asso-rest/**/dto/` |
| Controller endpoints | `@PreAuthorize(...)` on **every** endpoint method, expression inline |
| JPA entities | `@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder`, extends `BaseEntity` |

- Never instantiate injectable collaborators (`ObjectMapper`, repositories, ports, clients) inside a
  Spring component. Inject them, and inject real, spy or mock collaborators in tests.

---

## 7. Records and builders

- Always build `@RecordBuilder` records with the generated builder. Never call the canonical
  constructor: `FooBuilder.builder().bar(x).build()`, not `new Foo(x)`. **Why:** adding a field
  then breaks no call sites.
- Records are data carriers. No validation, defaults, normalisation or defensive copying in their
  canonical constructors.
- A type that truly needs constructor-enforced invariants becomes a normal immutable class (`final`
  fields, `@Getter`, `@Builder`), not a record.
- Business validation happens at the owning service or facade **write boundary**, before the value
  is built or saved. Check every create and update path. Mappers must be able to rebuild persisted
  data without triggering write-time rules.
- Records holding a secret (a raw password) override `toString()` to hide it: the generated
  `toString()` prints every component, and records end up in logs and exception messages.
- Request DTO fields the client must state explicitly use a boxed type with `@NotNull` (`Boolean`,
  not `boolean`). Spring Boot 4 uses Jackson 3, which rejects a missing primitive with an unhelpful
  "Failed to read request" instead of a validation error.
- Add defensive copies only for a demonstrated mutation boundary. Image bytes are large: do not copy
  them on construction and again on access.

---

## 8. Entities and mapping

### 8.1 BaseEntity

All entities extend `BaseEntity` and never redefine `id`, `created` or `updated`:

```java
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {
    @EqualsAndHashCode.Include
    @Id
    @Column(nullable = false, updatable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant created;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updated;

    @Override
    public final String toString() {
        return getClass().getSimpleName() + " " + id;
    }
}
```

JPA auditing must be enabled (`@EnableJpaAuditing`) in the application configuration.

### 8.2 Entity rules

- Keep entity annotations declarative. No Hibernate `@Formula` or other SQL embedded in entities.
  SQL goes into repository `@Query` methods or migrations.
- **Binary data:** map image bytes as a plain `byte[]` on a `bytea` column. Do **not** use `@Lob`:
  on PostgreSQL it maps to a large object (`oid`). Keep bytes in the dedicated image table, never in
  a row that is listed ([ADR-004](./decisions/ADR-004-images-in-database.md)).

### 8.3 Three-layer mapping

```
Entity (Lombok) ⇄ *EntityMapper (@Component) ⇄ Domain record (@RecordBuilder)
Domain record   ⇄ *DtoMapper    (@Component) ⇄ DTO (@RecordBuilder)
```

- `*EntityMapper`: `toEntity(domain)` / `toDomain(entity)`.
- `*DtoMapper`: not bidirectional by default. Add `toDomain(dto)` only for inbound (request) DTOs.
  Response-only DTOs have `toDto(domain)` only.
- No inline mapping in controllers or services. A new DTO in a real call path gets its mapper in the
  same change.
- Every new or changed mapper gets a mapper test (`*EntityMapperTest`, `*DtoMapperTest`) using
  `.usingRecursiveComparison()`.

---

## 9. Repository vs service responsibilities

- `asso-repository` bridges the database and the application. It performs DB operations and returns
  entities, projections or primitives. It does **not** apply business rules, assemble domain
  decisions or combine data from several sources.
- **Spring Data fragments are switched off** (`JpaConfig`: `repositoryImplementationPostfix`). By
  default Spring Data treats `UserRepositoryImpl` as a custom implementation of `UserRepository`
  because of the `Impl` suffix, and routes any method with the same signature back into it: infinite
  recursion (found in step 1, 2026-12-21). Never re-enable the default postfix. With fragments off, Spring Data
  repositories are injected into `*RepositoryImpl` with a plain `@Autowired`, like any other bean.
- Declare JPQL and native SQL with `@Query` / `@Modifying` on the Spring Data `*Repository`.
  `*RepositoryImpl` coordinates those methods. It never builds or runs queries through `EntityManager`.
- Core services and feature modules map raw data into domain records, combine results and apply all
  business rules.
- **No unused methods.** Do not add repository, service, facade or mapper methods without a real call
  path in the same change. Before keeping a new method, search for its call sites (`rg`) and remove
  dead declarations.

---

## 10. Controllers and security

- Every endpoint has `@PreAuthorize` with explicit roles, written inline:
  `@PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")`. Roles: `ADMIN`, `PLAYER`. Public endpoints (register, login) use `("permitAll()")`, so
  that every endpoint still states its rule explicitly.
- Admin-only actions (queue kick and priority, settings, base-set upload, moderation, dinner start)
  are `hasRole('ADMIN')`.
- The URL-level security rule permits every request, so `@PreAuthorize` is the only gate.
  `EndpointSecurityIntegrationTest` enforces its presence on every `com.ass` endpoint. Do not weaken
  or bypass that test.
- Never expose a state-changing `GET`: CSRF protection relies on `SameSite=Lax` cookies, which still
  travel on cross-site `GET` navigations ([ADR-006](./decisions/ADR-006-authentication.md)).
- HTTP access control lives at the controller boundary. Business invariants live in the owning core
  service or feature. Examples: "player has opted in to the gacha", "player is not banned", "player
  owns this item before seeing its image". Opt-in is enforced in the backend, never only by hiding UI.
- Prefer explicit domain exceptions (`*NotFoundException`) over returning `null`.
- Never call `Optional.get()`. Use `.orElseThrow(() -> new XNotFoundException(id))`.
- Authentication: signed tokens in HttpOnly cookies ([ADR-006](./decisions/ADR-006-authentication.md)).

---

## 11. Exceptions

- Not-found exceptions extend a common `NotFoundException extends RuntimeException`. Message pattern:
  `String.format("Activity with id %d not found", id)`.
- Global handling through `@ControllerAdvice` in `asso-rest`.
- Never swallow: an empty `catch` must at least log with context. Rethrow when appropriate.
- Never wrap needlessly: `throw e`, not `throw new RuntimeException(e)`.
- For null or blank input in exception messages, use explicit placeholders (`"(empty)"`) rather than
  `String.valueOf(...)`.

---

## 12. Transactions

- A service or facade method doing **two or more writes** is `@Transactional`.
- `@Transactional` on a `private` method does nothing (Spring AOP cannot intercept it). Use `public`
  methods only.
- Calling a `@Transactional` method from the same class bypasses the proxy, so no transaction starts.

---

## 13. Concurrency and state machines

*Added for this project. The reference project has the "lock the queue row" pattern but no general rule. Here
it is central: many phones act on the same queue at the same moment.*

- **Queues (implemented):** every transaction that changes queue state calls
  `QueueEntryCoreRepository.lockAllQueues()` as its **first** database call, including admin changes to
  an activity ([ADR-007](./decisions/ADR-007-single-queue-lock.md)). Reads that change nothing don't lock.
  A new queue-changing action that skips the lock, or reads before it, is a BLOCKER.
- **Pause and sessions (implemented):** every queue action starts with
  `QueueService.lockQueuesWhileRunning()`, which takes the lock and then refuses unless a session runs and
  the queues are not paused. Activity edits use `lockQueuesWhileNotPaused()` (no session needed). Pause,
  resume, session start and end take the lock without those refusals; the expiry of turn offers does
  nothing while paused or without a session.
- **Timers that must not run while paused** (play starts, offer deadlines, cooldown ends) are stored as
  instants. `resume()` shifts all of them by the pause duration. A new timer must be added to that shift.

- The queue (turn offer → playing → finished, skips, timeouts) and the gacha pending-pull / creation
  flow are **state machines**. Centralise their transition rules on the owning domain type or feature
  service. Reject actions that are invalid in the current state. Do not spread ad-hoc status checks
  across services.
- Every operation that reads state, decides and then writes on a shared aggregate (an activity's queue,
  a player's wallet, a pending pull) must **lock the aggregate's row** for the whole transaction,
  normally with a pessimistic write lock on a `@Query` repository method. Alternatively, it uses
  optimistic versioning and handles the conflict explicitly. Pick one per aggregate and document it
  next to the aggregate.
- Because uniqueness is enforced in application code (section 15), "check then insert" duplicate
  prevention is only correct under such a lock.
- Every operation must be safe to repeat: a double tap on "accept" or "pull" must not double-apply.
- Schedulers (turn-offer timeouts, dinner deadlines): separate the short database scan interval from
  the business deadline. Query only what is due. Document the interval choice next to the
  configuration. A scheduler belongs to the feature that owns the state.

---

## 14. Integration and retry safety

Relevant to Discord notifications today and to any future extracted service:

- Separate permanent business outcomes from transient dependency failures. A Discord outage must not
  be recorded as "notified".
- Advance success markers only after the outcome they represent is durable.
- A failing optional integration (Discord) must never roll back or block a queue transition.

---

## 15. SQL and Flyway migrations

### 15.1 Location and naming

- `asso-application/src/main/resources/db/migration/`
- `V{N}__{description}.sql` (double underscore). Never edit a migration that has run anywhere. Add a
  new one. Avoid version collisions.

### 15.2 Table template (PostgreSQL translation of the reference project rule)

| reference project (SQL Server) | ass-orchestrator (PostgreSQL) |
|------------------------|-------------------------------|
| `id BIGINT IDENTITY(1,1) PRIMARY KEY` | `id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY` |
| `created DATETIME2 NOT NULL DEFAULT SYSDATETIME()` | `created TIMESTAMPTZ NOT NULL DEFAULT now()` |
| `updated DATETIME2 NOT NULL DEFAULT SYSDATETIME()` | `updated TIMESTAMPTZ NOT NULL DEFAULT now()` |
| `VARBINARY(MAX)` | `BYTEA` |
| `NVARCHAR(n)` | `VARCHAR(n)` / `TEXT` (UTF-8 database) |

```sql
CREATE TABLE gacha_item (
    id          BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    created     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated     TIMESTAMPTZ NOT NULL DEFAULT now(),
    name        VARCHAR(200) NOT NULL,
    image_id    BIGINT NOT NULL,
    CONSTRAINT fk_gacha_item_image FOREIGN KEY (image_id) REFERENCES image (id) ON DELETE NO ACTION
);
CREATE INDEX ix_gacha_item_image_id ON gacha_item (image_id);
```

`BY DEFAULT` (not `ALWAYS`) lets test fixtures insert explicit ids.
(Illustrative example only; the real gacha schema is not designed yet.)

### 15.3 Guardrails (kept from the reference project)

- Every table has `id`, `created`, `updated`.
- Foreign keys use `ON DELETE NO ACTION`. **No `ON DELETE CASCADE`.** Cascades are explicit, ordered
  deletes in service code (for example, deleting a user removes their queue entries, collection,
  achievements and dinner responses first).
- No `CHECK` constraints for business rules.
- No `UNIQUE` constraints for business rules. Uniqueness is enforced in application code, under the
  lock described in section 13.
- **Exception (DECIDED 2026-12-21): identity invariants** get a `UNIQUE` constraint, for example a
  username (case-insensitive: a unique index on `lower(username)`). An application-only
  check-then-insert races when two registrations arrive at the same instant. The application still
  checks first, to return a clear error. The constraint is the safety net, and its violation is
  translated to the same domain exception. Any other `UNIQUE` needs its own recorded decision.
  Recorded so far: usernames, activity display names (both case-insensitive, decided 2026-12-21), and gacha item names
  (case-insensitive, decided 2026-12-23).
- Table names follow the feature prefixes in [architecture → data ownership](./architecture.md#data-ownership).

### 15.4 Added for PostgreSQL

- PostgreSQL does **not** create indexes for foreign-key columns automatically. Add an index for
  every FK column used in lookups or joins.

### 15.5 Migration change separation

The reference project requires migrations in a separate PR and branch. **Dropped** (DECIDED 2026-12-21):
migrations ship in the same PR as the code that needs them. They still follow every other rule in
this section.

---

## 16. Query efficiency

- No repository calls inside loops (N+1). Fetch what the loop needs in one query.
- Use `JOIN FETCH` or projections when a loop touches a lazy association.
- Never load image bytes when listing (see section 8.2).

---

## 17. Testing

- **Integration tests** extend `AbstractIntegrationTest` (Testcontainers **PostgreSQL**, MockMvc,
  JdbcTemplate) in `asso-application`. Reuse its helpers (`insertPlayer()`, `setupAdminUser()`, …).
  Never duplicate setup code.
- Integration tests that insert into several tables clean up **all** of them in reverse FK order.
- Test persistence against the current schema with the standard fixtures. Do not assert exact column
  lists or replay historical migrations.
- **Unit tests:** `@ExtendWith(MockitoExtension.class)` with `@InjectMocks`, `@Mock`, `@Spy`.
- **Mapper tests:** `@InjectMocks` mapper, `@Spy` dependencies, `.usingRecursiveComparison()`.
- Tests must add value: happy path, failure path and edge cases. The queue and gacha state machines
  also need **concurrency tests** (two simultaneous accepts or pulls on the same aggregate).
- The fairness algorithm and the adaptive creation probability are pure logic. Unit-test them
  exhaustively, including the [reference scenario](../../docs/product/queue.md#q-d1--fairness-based-on-cycles-not-fifo-decided).

---

## 18. Minimal change and no speculation

- The smallest change that reaches the goal cleanly. Reuse existing abstractions. Extend, do not
  restructure.
- Before coding a workflow, write down its states, transitions, actions and failure outcomes. Do not
  add speculative states, settings, endpoints or DTO fields with no real call path.
- Repository consistency beats local convenience: when a small shortcut competes with an established
  pattern, follow the pattern.

---

## 19. Mandatory pre-change consistency pass

Before designing or implementing:

1. Read the docs for the affected area: this contract, [architecture](./architecture.md), the
   feature spec and [open questions](../../docs/open-questions.md).
2. Read the closest existing implementations and their tests, at least two when they exist.
3. Trace the complete owning path: controller → DTO mapper → facade/service → port →
   `*RepositoryImpl` → entity mapper → migration → wiring.
4. `rg` for existing abstractions, naming, injection style and every call site of what you change.
5. For a contract the dashboard consumes, compare backend DTOs and state transitions with the
   dashboard's types and usage before calling either side complete.

---

## 20. Self-review before declaring a change ready

- Review the complete diff against the target branch, not only the last commit.
- `git diff --check`. Search for dead declarations, direct constructor calls on builder records,
  missing `@Autowired`, fully-qualified types in method bodies, missing mapper tests, and missing
  `@PreAuthorize`.
- Trace the happy path, every terminal state, every failure, repeated requests and concurrent
  requests. Each materially different outcome has a test.
- `./mvnw spotless:check` and the relevant tests pass.
- Recheck [architecture.md](./architecture.md) and the diagrams if ownership, facades, ports or
  runtime flow changed.
- **Ownership check (project-specific):** can Guillaume explain every line of the change? If a
  piece needs "trust me", simplify it or document the reasoning.

---

## Provenance: what changed compared to the reference project

| reference project rule | Here | Why |
|----------------|------|-----|
| Layers, exceptions in core, module dependency direction, naming, annotations, records/builders, BaseEntity, mapping chain, repository/service split, transactions, exception handling, N+1, testing patterns, self-review, minimal change, pre-change pass | **Kept** | Same mentality, same conventions across projects |
| SQL Server migration template | **Translated** to PostgreSQL | [ADR-003](./decisions/ADR-003-postgresql.md) |
| "Feature module implements a core port" (feature-module example) | **Extended** into the facade pattern and feature boundaries (2.4) | Business features here are modules, not adapters ([ADR-002](./decisions/ADR-002-modular-orchestrator.md)) |
| Lock the queue row (CV queue) | **Generalised** into section 13 | Concurrent phones on shared queues and wallets |
| — | **Added:** table prefixes and data ownership, FK indexes, `@Lob` pitfall, opt-in enforcement, ownership check | Extractability, PostgreSQL specifics, project goals |
| Cloud-provider identity and infrastructure-as-code rules, model prompts in `.txt`, extraction schema ownership, Thymeleaf template rules, OAuth `state` / cookie-manager rules, thin downstream proxies, raw JWT `Authorization` header | **Dropped** | No such integrations here. Authentication has its own decision ([ADR-006](./decisions/ADR-006-authentication.md)). Thin proxies come back if a feature is extracted |
| Migrations in a separate PR/branch | **Dropped** | Solo project: no review-ordering benefit (decided 2026-12-21) |
| `@Lazy` on Spring Data repositories injected into `*RepositoryImpl` | **Dropped** | It worked around Spring Data treating `*RepositoryImpl` as a repository fragment; fragments are switched off instead (section 9). Decided 2026-12-21 |
| No `UNIQUE` constraints | **Kept, with an exception** for identity invariants (usernames) | Application-only uniqueness races (decided 2026-12-21) |
