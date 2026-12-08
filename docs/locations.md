# Phase 04 location foundation

Phase 04 currently provides the secure tenant-scoped foundation for branches,
stores, warehouses, storage hierarchy, assignments, warehouse links, transfer
routes, and lifecycle history.

Implemented endpoints:

- `POST/GET /api/v1/branches`
- `POST/GET /api/v1/stores`
- `POST/GET /api/v1/warehouses`
- `POST /api/v1/{branch|store|warehouse}/{id}/status`

The tenant is taken from the validated JWT tenant claim and membership is checked
server-side. Client-supplied tenant identifiers are not accepted. Store and
branch creation validates the parent business and lifecycle status. Warehouse
ownership is explicit: `BUSINESS` warehouses cannot have a branch, while
`BRANCH` warehouses must have one.

`V4__locations.sql` contains composite tenant-aware foreign keys, lifecycle
constraints, unique tenant-scoped codes, head-office/default-location guards,
storage hierarchy tables, assignment tables, store-warehouse links, transfer
routes, and status history.

Not yet implemented: full settings CRUD, operating-hours calculation, location
JWT switching, manager/employee assignment APIs, dashboards, RLS policies,
Redis invalidation, notifications/outbox, and PostgreSQL integration execution.
Inventory movement and POS operations are intentionally outside this phase.
