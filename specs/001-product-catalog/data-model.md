# Data Model: Product Catalog (Read-Only)

**Feature**: `specs/001-product-catalog/spec.md`  
**Date**: 2026-12-08

## Entity: Product (catalog item)

Represents a sellable granola item in the Treats by DI catalog (public read model). Internal persistence entity is separate from the API response DTO.

### Logical fields (API-facing, via DTO)

| Field | Type (API / JSON) | Type (Java, planned) | Rules / notes |
|-------|-------------------|----------------------|---------------|
| `id` | number (integer) | `Long` | Public identifier; path param for single product. |
| `name` | string | `String` | Required, non-empty in valid published data. |
| `description` | string | `String` | Required in valid published data (Bosnian text as specified). |
| `price` | number | `BigDecimal` | BAM (KM). Serialized as JSON number with **exactly two decimal places** (e.g. `13.00`). No currency symbol. |
| `packageWeight` | integer | `Integer` | Grams (e.g. `500`). |
| `available` | boolean | `boolean` / `Boolean` | Only `true` items are returned by `GET /api/v1/products` and are retrievable by `GET /api/v1/products/{id}`; `false` means hidden from public catalog (API behaves as 404). |

### Internal persistence (conceptual, not exposed)

Table name: `products`. Proposed MySQL columns (as defined in this feature plan):

| Column | Type (MySQL) | Notes |
|--------|--------------|-------|
| `id` | `BIGINT AUTO_INCREMENT PRIMARY KEY` | Maps to API `id` (`Long`). |
| `name` | `VARCHAR(255) NOT NULL` | Required. |
| `description` | `TEXT NOT NULL` | Required (Bosnian text as specified). |
| `price` | `DECIMAL(10,2) NOT NULL` | Required; BAM (KM), two decimal places in storage/meaning. |
| `package_weight_grams` | `INT NOT NULL` | Required; grams (initially `500`). |
| `available` | `BOOLEAN NOT NULL` | Required; only `true` is exposed via public read APIs. |

Constraints/validation (conceptual):

- `name`, `description`, `price`, `package_weight_grams`, `available` must be present for any row intended for public listing; missing required fields for a row that would be exposed is a data integrity issue (API may return 5xx per spec edge cases).
- No foreign keys defined in this feature.

### State / visibility rules

- **Public list** (`GET /api/v1/products`): include only rows where `available == true`, ordered by `id` ascending (per plan).
- **Public single** (`GET /api/v1/products/{id}`): return resource only if row exists **and** `available == true`; otherwise treat as not found (404).

### Initial seed data (reference only — do not invent beyond this)

From feature spec (all `package_weight_grams = 500`, `available = true`):

1. Granola s orasima — “Zobene pahuljice, sjemenke lana, orasi, med, kokosovo ulje.” — 13.00
2. Granola s bademima i tamnom čokoladom — “Zobene pahuljice, sjemenke lana, bademi, komadići tamne čokolade, med i kokosovo ulje.” — 16.00
3. Granola s bademima, bijelom čokoladom i kokosom — “Zobene pahuljice, sjemenke lana, bademi, kokos, komadići bijele čokolade, med i kokosovo ulje.” — 18.00
4. Granola s bademima — “Zobene pahuljice, sjemenke lana, bademi, med, kokosovo ulje.” — 14.00
5. Granola s lješnjacima, narančom i tamnom čokoladom — “Zobene pahuljice, sjemenke lana, lješnjaci, ribana korica naranče, komadići tamne čokolade, kakao prah, med, kokosovo ulje.” — 18.00
6. Granola s pistacijama i brusnicama — “Zobene pahuljice, sjemenke lana, bundeve i suncokreta, pistacije, brusnice, med, kokosovo ulje.” — 18.00

Seed data is applied via Flyway migrations per constitution. **Flyway V2** inserts exactly these six initial products with **explicit IDs 1–6**; **future products use database-generated IDs** (`AUTO_INCREMENT`).