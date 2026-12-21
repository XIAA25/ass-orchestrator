# ADR-003 — PostgreSQL as the database

- Status: Accepted (Guillaume delegated the choice between MS SQL Server and PostgreSQL; recommendation confirmed 2026-12-21)
- Date: 2026-12-21

## Context

Guillaume left the choice between MS SQL Server (the reference project's database) and PostgreSQL to the
assistant. Relevant forces:

| Force | Fact | Confidence |
|-------|------|-----------|
| Installations run on hobbyist hardware (goal G4: other arcade owners) | Home servers are often ARM machines (Raspberry Pi, Apple Silicon). The official SQL Server Linux container images are x86-64 only. The PostgreSQL images are multi-architecture | KNOWN for the PostgreSQL images. HIGH for SQL Server (Microsoft supports Linux on x64 only; the ARM option, Azure SQL Edge, was retired) |
| Memory | SQL Server on Linux requires at least 2 GB RAM. PostgreSQL runs comfortably in a few hundred MB | KNOWN (documented minimum) |
| Licensing for production use | SQL Server Developer edition is not licensed for production. Express is free but has database-size and resource caps, which matter because we store images in the database (ADR-004). PostgreSQL has no edition limits | KNOWN in principle. Verify the current Express cap if this ever matters |
| v2 data | Not a factor: the ASS starts with a fresh database (DECIDED 2026-12-21). v2 runs PostgreSQL 17, so v2 experience carries over | KNOWN |
| Binary storage | PostgreSQL `bytea` holds up to 1 GB per value. Character images are well below that | KNOWN |
| Familiarity / rule reuse | The reference project's migration rules are written for SQL Server (`IDENTITY(1,1)`, `DATETIME2`, `SYSDATETIME()`). They need translating | KNOWN; small cost, translation table in the [Java contract](../java-contract.md#15-sql-and-flyway-migrations) |
| Test speed | Testcontainers PostgreSQL starts in seconds. The SQL Server container is about 1.5 GB and slower to start | HIGH |

## Decision

**PostgreSQL**, pinned to a major version in docker compose (PROPOSED: 18, the current major).

## Alternatives considered

- **MS SQL Server.** Pro: same dialect as the reference project, rules copy over unchanged. Con: x86-only
  images, 2 GB RAM minimum and licence caps. Those three hurt goal G4 directly. Rejected.

## Consequences

- The reference project migration rules are translated once (see the Java contract).
- Flyway needs the `flyway-database-postgresql` module (Flyway 10+ ships database support separately).
- **Pitfall to remember:** with Hibernate on PostgreSQL, `@Lob byte[]` maps to a large object
  (`oid`), not `bytea`. Map image bytes as a plain `byte[]` on a `bytea` column, and cover it with an
  integration test. Confidence: LIKELY for Hibernate 7. Verify when the first image entity is written.
