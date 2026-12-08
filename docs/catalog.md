# Phase 06 product catalog foundation

The catalog is tenant-owned and uses the product variant as the stable future
inventory/sales reference. The current increment adds categories, brands, tax
classes, units of measure, products, variants, attributes, barcodes, images,
price lists, prices, availability, tracking policies, bundles, and import/export
job metadata.

Implemented endpoints:

- `POST/GET /api/v1/catalog/categories`
- `POST/GET /api/v1/catalog/brands`
- `POST/GET /api/v1/catalog/units`
- `POST/GET /api/v1/catalog/products`
- `GET /api/v1/catalog/products/{id}`
- `GET /api/v1/catalog/products/{id}/variants`
- `POST /api/v1/catalog/variants/{variantId}/barcodes`
- `POST /api/v1/catalog/products/{id}/status`

All catalog queries derive the tenant from the validated JWT and verify active
business membership. Prices, costs, quantities, and conversion factors use
PostgreSQL `NUMERIC`; no floating-point monetary fields are used. Product
activation requires an active sellable variant with a SKU and base unit.

Not yet implemented: complete product update/duplicate flows, variant attribute
management, price-list APIs, availability APIs, image/object-storage handling,
bundle editing, barcode label generation, imports/exports, Redis invalidation,
PostgreSQL RLS policies, and full PostgreSQL catalog security tests.
