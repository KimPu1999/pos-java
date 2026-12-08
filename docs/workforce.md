# Phase 05 workforce foundation

This increment adds tenant-scoped employee, department, job-position, onboarding
history, custom-role, and scoped-role-assignment database foundations.

Implemented endpoints:

- `POST/GET /api/v1/workforce/employees`
- `POST /api/v1/workforce/employees/{id}/status`
- `POST/GET /api/v1/workforce/departments`
- `POST/GET /api/v1/workforce/positions`
- `POST/GET /api/v1/workforce/roles`

Employee codes use a row-locked tenant sequence (`EMP-000001` by default), not
`MAX(employee_code)`. Linked memberships, departments, positions, reporting
managers, and status changes are validated against the current tenant. Draft
employees may exist without a membership; activation requires an active linked
membership.

The migration also creates employee histories, onboarding/offboarding task tables,
document/contact tables, import-job tracking, tenant custom roles, and scoped role
assignment storage. Authentication accounts remain global and are not duplicated.

Not yet implemented: full invitation acceptance/onboarding orchestration, HR
document storage, assignment/manager APIs, role-permission editing endpoints,
offboarding session/cache invalidation, RLS policies, Redis integration, Excel
imports, and complete PostgreSQL security tests.
