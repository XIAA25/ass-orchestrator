# ADR-004 — Images stored in the database

- Status: Accepted (DECIDED by Guillaume)
- Date: 2026-12-21

## Context

Character images (100–300 in the base set, then growing as players extend the pool) were files in v2
(`gacha/<rarity>/*.png`). In the ASS the database stores them. That gives one thing to back up (the
database volume), no shared file volume between containers, and transactional consistency between a
character and its image.

## Decision

- Images live in a dedicated table (`image`) with the bytes in a `bytea` column, the
  content type, the size and a content hash.
- Domain rows (for example a gacha character) **reference** an image by id. They never embed the
  bytes. Listing characters must not load image bytes.
- Images are served by a dedicated endpoint (`GET /api/images/{id}`; item images have their own, which check who asks) with long-lived cache
  headers. An image's bytes never change after creation: a replacement is a new image with a new id,
  so caching is safe.
- Uploads are validated in the backend: maximum size (setting), allowed types checked against the
  file's actual bytes (magic numbers), not just the declared content type.

## Shrinking (DECIDED by Guillaume, 2026-12-23)

- An **item's** image is stored with sides of at most 800 pixels, as a JPEG (quality 85%) or a PNG, whichever is smaller;
  always a PNG when something is transparent. The original (up to 10 MB) is not kept. The logo is stored as uploaded.
- `ImageShrinker` draws the picture again: a phone photo is turned upright first, and the hidden data in the file (such as
  where a photo was taken) is gone. An animation keeps only its first frame.
- More than 50 million pixels is refused before unpacking, large pictures are read with fewer pixels, and it happens one
  picture at a time: unpacking must not use up the server's memory.
- **Library:** TwelveMonkeys ImageIO (BSD licence, pure Java), because Java can't read WebP. Its JPEG reader also tells how
  a photo was held. For WebP it doesn't: a WebP that relies on such a note is stored sideways. That is rare, because
  phones save photos as JPEG.

## Alternatives considered

- **Files on a volume / object storage (S3, MinIO).** The usual choice at scale. Rejected because it
  was a decision by Guillaume, and because at this scale (hundreds to low thousands of images) the
  database is adequate and simpler to operate.

## Consequences

- Database backups grow with the images: with shrinking, an estimated 30 to 60 MB for 300 photos. Acceptable at this scale. Watch it if players
  create very many items.
- See the `@Lob` / `oid` pitfall in [ADR-003](./ADR-003-postgresql.md#consequences).
- Uploads are user-controlled input (players create characters). Size limits, type checks and admin
  moderation are part of the gacha design, not an afterthought.
