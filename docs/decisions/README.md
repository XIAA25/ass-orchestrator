# Backend Architecture Decision Records

| ADR | Title | Status |
|-----|-------|--------|
| [ADR-002](./ADR-002-modular-orchestrator.md) | One orchestrator made of extractable modules | Accepted |
| [ADR-003](./ADR-003-postgresql.md) | PostgreSQL as the database | Accepted |
| [ADR-004](./ADR-004-images-in-database.md) | Images stored in the database | Accepted |
| [ADR-005](./ADR-005-reference-conventions.md) | Java 21 / Spring Boot / Flyway, with the reference project conventions | Accepted |
| [ADR-006](./ADR-006-authentication.md) | Authentication: signed tokens in HttpOnly cookies, adapted for a LAN | Accepted |
| [ADR-007](./ADR-007-single-queue-lock.md) | One lock for all queue changes | Accepted |

ADR-001 (separate repositories) is a workspace-level decision. It lives in the workspace root
`docs/decisions/`, together with the ADR template. ADR numbers are global across both locations.
