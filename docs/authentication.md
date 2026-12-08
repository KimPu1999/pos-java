# Phase 02 authentication architecture

The API uses short-lived RS256 JWT access tokens and database-backed opaque refresh tokens. Access tokens contain a session ID, user ID, security version, issuer, audience, unique JWT ID, and permissions loaded from active server-side role assignments. Refresh tokens are SHA-256 hashed, rotated transactionally, and grouped into families; reuse revokes the family.

Clients should keep access tokens in memory. Browser refresh credentials must be moved to an HttpOnly, Secure, restricted-path cookie when browser-cookie flow is enabled; mobile clients use the documented bearer refresh request and OS-secure storage. The current Phase 02 implementation exposes the refresh request body flow and does not claim browser-cookie flow or MFA as complete.

## Public endpoints

`POST /api/v1/auth/register`, `/login`, `/refresh`, `/verify-email`, `/forgot-password`, and `/reset-password` are public. Registration never accepts roles or tenant IDs. Forgot-password responses are intentionally non-enumerating.

## Protected endpoints

`GET /api/v1/auth/me`, `POST /change-password`, `/logout`, `/logout-all`, `GET /sessions`, `DELETE /sessions/{id}`, and RBAC endpoints require a validated Bearer JWT. Session operations always include the authenticated user ID in their database predicates.

## RBAC

Permissions are namespaced (`product.create`, `sale.create`, `role.assign`, etc.). Permission claims are produced from active `user_roles -> role_permissions` joins. Business roles require tenant scope. Platform-role assignment additionally requires `platform.manage`; tenant headers are never used as authorization.

## Production configuration

Set `JWT_PRIVATE_KEY_PATH` and `JWT_PUBLIC_KEY_PATH` to PEM files, `JWT_ISSUER`, and `JWT_AUDIENCE`. Production startup rejects missing signing keys. Configure SMTP and set `MAIL_ENABLED=true`; registration/reset operations fail safely if delivery is not configured rather than claiming an email was sent.

## Known Phase 02 boundaries

TOTP enrollment/challenge, MFA recovery codes, browser-cookie CSRF flow, full bootstrap command, and production Redis/PostgreSQL integration execution require the next implementation pass/environment validation. They are not represented as completed features.
