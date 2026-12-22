# ADR-006 — Authentication: signed tokens in HttpOnly cookies, adapted for a LAN

- Status: Accepted
- Date: 2026-12-21
- Product side: [accounts and authentication](../../../docs/product/accounts-and-auth.md)

## Context

- Players register and log in with a username and password (as in v2). At registration they opt in
  or out of the meta-game: the gacha and the achievements together, as one choice.
- The dashboard is a separate application. Real-time updates will probably use Server-Sent Events.
  The browser `EventSource` API cannot send custom headers, so credentials must travel in a cookie.
- The reference project issues HS256 JWTs (Nimbus JOSE + JWT) in HttpOnly cookies flagged
  `Secure` + `SameSite=None`.
- **KNOWN:** browsers drop `Secure` cookies set over plain HTTP, and reject `SameSite=None` without
  `Secure`. Home arcades are usually reached over `http://<LAN IP>`. Copying those flags would make
  login impossible.

## Decision

### Tokens

- HS256 JWTs signed with Nimbus JOSE + JWT. The secret comes from `JWT_SECRET` (at least 32 bytes).
  The application refuses to start without it.
- Claims: `sub` = user id, `token_type` = `access` or `refresh`, `iat`, `exp`. (Not `typ`, which
  JOSE already uses as a header parameter.) **The role is not in the
  token.** Every authenticated request loads the user (one primary-key lookup). Banning a user or
  changing a role takes effect on the next request.
- Access token: 15 minutes. Refresh token: 30 days. Each refresh issues a new pair.

### Cookies

| Cookie | Path | Lifetime | Flags |
|--------|------|----------|-------|
| `access_token` | `/` | 15 min | HttpOnly, `SameSite=Lax`, `Secure` = `COOKIE_SECURE` (default `false`) |
| `refresh_token` | `/api/authentication` | 30 days | same |

- Dashboard and API share one origin (the dashboard proxies `/api`), so no CORS configuration exists.
- CSRF tokens are disabled, as in the reference project. `SameSite=Lax` keeps cookies off cross-site
  `POST`/`PUT`/`DELETE` requests. Consequence: **no state-changing `GET` endpoints, ever.**

### Endpoints

| Method | Path | Access | Result |
|--------|------|--------|--------|
| `POST` | `/api/authentication/register` | public | `201`, cookies set (registering logs you in, as in v2), body = the user. `metaGameOptIn` (gacha and achievements together) is **required**: the player states the choice |
| `POST` | `/api/authentication/login` | public | `200`, cookies set, body = the user; `409` for a banned player, only after the right password |
| `POST` | `/api/authentication/refresh` | refresh cookie | `200`, new cookie pair, body = the user; `401` if missing, invalid, or the user is gone or banned |
| `POST` | `/api/authentication/logout` | public | `204`, both cookies cleared |
| `POST` | `/api/authentication/reset-password` | public | `200`, cookies set. Needs the username, the admin's code and the new password; `400` with one same answer for an unknown username and a wrong, used or expired code; `409` for a banned player |
| `PUT` | `/api/users/me/password` | `ADMIN`, `PLAYER` | `204`. Needs the current password; `400` when it is wrong (a `401` would make the dashboard refresh its tokens), `409` for an admin |
| `POST` | `/api/admin/users/{id}/password-reset-code` | `ADMIN` | `201`, the code and its expiry; `409` when the user is an admin |
| `POST` | `/api/admin/users/{id}/ban`, `/unban` | `ADMIN` | `200`, the user; `ban` is `409` for an admin. Repeating either changes nothing |
| `GET` | `/api/users/me` | `ADMIN`, `PLAYER` | `200`, the current user |

Errors are RFC 9457 problem details: `400` validation, `401` bad credentials or missing/invalid
token, `409` username taken. Login answers unknown username and wrong password with the **same**
`401`, and spends the same hashing time in both cases, so it does not reveal which usernames exist.

### Credentials

- Username: 3–32 characters from letters, digits, `_`, `-` and `.`, trimmed. Stored as typed, unique
  **case-insensitively** (unique index on `lower(username)`, per the identity-invariant exception in
  the [Java contract](../java-contract.md#153-guardrails-kept-from-the-reference-project)).
- Password: at least 8 characters and at most 72 bytes in UTF-8. 72 bytes is BCrypt's input limit,
  and Spring Security rejects longer input rather than silently truncating it. Hashed with BCrypt.

- **Reset code** (added 2026-12-22): 8 characters without look-alikes, from `SecureRandom`; one per user, valid for one
  hour, stored as a BCrypt hash. Using it or changing the password clears it. An admin creates it and passes it on.

### First admin

On application start, if `ADMIN_USERNAME` and `ADMIN_PASSWORD` are both set and no user with that
username exists, the orchestrator creates it with role `ADMIN`, opted in to the meta-game. An existing user
is never modified. **An admin's password cannot be changed or reset in the app** (decided 2026-12-22): it stays the
one in the configuration, which the admin owns. If the variables are absent, startup logs a warning and continues.

### Endpoint authorization

The URL-level rule permits every request; each endpoint states its rule with `@PreAuthorize`
(`permitAll()` for the public ones). `EndpointSecurityIntegrationTest` fails the build when an
endpoint in `com.ass` lacks `@PreAuthorize`, so a forgotten annotation cannot silently create a
public endpoint.

### Swagger

springdoc-openapi serves the UI at `/swagger` and the spec at `/api-docs`, both public. They are on
the same origin as the API, so logging in through Swagger sets the cookies and later "Try it out"
calls are authenticated.

## Alternatives considered

- **Server-side sessions (Spring Session in PostgreSQL).** Instant revocation by design. Rejected
  in favour of the reference project's pattern; the per-request user lookup covers revocation needs.
- **JWT in the `Authorization` header.** The token would have to live in frontend JavaScript (XSS
  exposure), and SSE could not send it. Rejected.
- **A single long-lived token without refresh.** Simpler. Rejected to stay with the chosen access +
  refresh pattern.

## Consequences

- **Known limitation:** tokens are stateless. Logging out clears the cookies on that device, but a
  copied refresh token stays valid until it expires (30 days), unless the user is banned. A
  server-side revocation mechanism would need a new decision. **Changing or resetting a password does not log out
  other devices** for the same reason (decided 2026-12-22: not worth a counter in every token and check).
- No brute-force protection (rate limiting) yet. Acceptable on a LAN; revisit for internet-exposed
  installations.
- The dashboard must call `/api/authentication/refresh` when it receives a `401` and retry once.
