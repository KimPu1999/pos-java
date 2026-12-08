# Phase 07 procurement foundation

The current increment adds tenant-scoped supplier and purchase-order foundations.
Supplier codes and purchase-order numbers use the locked `business_sequences`
table. Purchase-order totals are calculated server-side with `BigDecimal`; client
totals are never trusted. Purchase lines snapshot SKU and product name and reject
inactive or non-purchasable variants.

Implemented endpoints:

- `POST/GET /api/v1/procurement/suppliers`
- `POST /api/v1/procurement/suppliers/{id}/status`
- `POST/GET /api/v1/procurement/purchase-orders`
- `POST /api/v1/procurement/purchase-orders/{id}/status`

`V7__suppliers_and_purchasing.sql` also creates supplier contacts, addresses,
restricted bank-account metadata, supplier products/prices/contracts, purchase
order items/history, goods-receipt foundation, supplier-invoice foundation,
documents, and procurement outbox records.

Not yet implemented: requisitions/RFQs/quotations, approval policies, complete
receiving and quality inspection, invoice three-way matching, payments, returns,
landed costs, encrypted bank-account service, notifications, RLS, and full
PostgreSQL procurement security tests. Inventory and accounting posting are
intentionally deferred.
