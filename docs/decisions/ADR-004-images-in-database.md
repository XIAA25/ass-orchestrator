# ADR-004 — Images stored in the database

- Status: Accepted (DECIDED by Guillaume)
- Date: 2026-12-21

## Context

Character images (100–300 in the base set, then growing as players extend the pool) were files in v2
(`gacha/<rarity>/*.png`). In the ASS the database stores them. That gives one thing to back up (the
database volume), no shared file volume between containers, and transactional consistency between a
character and its image.

## Decision

- Images live in a dedicated table (PROPOSED name: `image`) with the bytes in a `bytea` column, the
  content type, the size and a content hash.
- Domain rows (for example a gacha character) **reference** an image by id. They never embed the
  bytes. Listing characters must not load image bytes.
- Images are served by a dedicated endpoint (PROPOSED: `GET /api/images/{id}`) with long-lived cache
  headers. An image's bytes never change after creation: a replacement is a new image with a new id,
  so caching is safe.
- Uploads are validated in the backend: maximum size (setting), allowed types checked against the
  file's actual bytes (magic numbers), not just the declared content type.

## Alternatives considered

- **Files on a volume / object storage (S3, MinIO).** The usual choice at scale. Rejected because it
  was a decision by Guillaume, and because at this scale (hundreds to low thousands of images) the
  database is adequate and simpler to operate.

## Consequences

- Database backups grow with the images. Acceptable at this scale. Watch it if extends become very
  frequent.
- See the `@Lob` / `oid` pitfall in [ADR-003](./ADR-003-postgresql.md#consequences).
- Uploads are user-controlled input (players create characters). Size limits, type checks and admin
  moderation are part of the gacha design, not an afterthought.
