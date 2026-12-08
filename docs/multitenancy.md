# Phase 03 multi-tenancy foundation

This phase adds the first production path for tenant onboarding:

1. An authenticated user with a verified email creates a business application.
2. The applicant submits the draft for platform review.
3. A platform-authorized operator approves or rejects the application.
4. Approval creates the canonical business, owner membership, owner role assignment,
   default settings, security settings, FREE subscription, and usage-limit row.
5. The owner lists active memberships and can exchange an access token for a
   selected business through tenant switching.

## Relevant endpoints

| Method | Endpoint | Authorization |
|---|---|---|
| POST | `/api/v1/business-applications` | authenticated, verified user |
| GET | `/api/v1/business-applications/me` | authenticated |
| GET | `/api/v1/business-applications/{id}` | applicant only |
| POST | `/api/v1/business-applications/{id}/submit` | applicant only |
| GET | `/api/v1/platform/business-applications` | `platform.application.read` |
| POST | `/api/v1/platform/business-applications/{id}/approve` | `platform.business.approve` |
| POST | `/api/v1/platform/business-applications/{id}/reject` | `platform.business.approve` |
| GET | `/api/v1/businesses/mine` | authenticated |
| POST | `/api/v1/auth/switch-tenant` | authenticated active member |
| POST | `/api/v1/platform/businesses/{id}/status` | `platform.business.suspend` |

The tenant switch token contains `tenant_id`, `membership_id`, and server-derived
permission scopes. `TenantResolverFilter` validates the active membership and
business status before setting the request tenant context. Business APIs must use
that context and must not accept a tenant identifier from an untrusted request body.

## Database

`V3__business_multi_tenancy.sql` adds business types, subscription plans,
applications, canonical businesses, memberships, settings, security settings,
subscriptions, usage limits, status history, invitations, and addresses. The
legacy authentication tables remain available for Phase 02 compatibility.

## Explicit Phase 03 limitations

The following are schema/foundation work only or remain for the next increment:

- PostgreSQL RLS policies and transaction-local `set_config` integration.
- Invitation token service, resend/revoke/accept endpoints, and email outbox.
- Member listing, role changes, suspension/removal, and ownership transfer APIs.
- Business profile/settings/branding CRUD and object-storage integration.
- Subscription checkout, plan changes, billing webhooks, and limit enforcement.
- Dashboard aggregations, search/filter pagination, audit export, and notifications.
- Full PostgreSQL/Redis integration execution requires local Docker/Testcontainers.

