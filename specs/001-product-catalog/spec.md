# Feature Specification: Product Catalog (Read-Only, Public API)

**Feature Branch**: `001-product-catalog`  
**Created**: 2026-12-08  
**Status**: Draft  
**Input**: User description: “Create the specification for the first backend feature: Product Catalog for Treats by DI (read-only public API).”

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Browse available granola products (Priority: P1)

As a shopper visiting the Treats by DI online shop (frontend in a separate repository), I want to retrieve the list of granola products that are available for sale so that I can see what I can buy right now.

**Why this priority**: This is the core read experience for the catalog; without a list of available products, the shop cannot present offerings.

**Independent Test**: Can be fully tested by calling `GET /api/v1/products` and verifying only available products are returned with the required fields.

**Acceptance Scenarios**:

1. **Given** the catalog contains one or more products marked as available, **When** a client requests `GET /api/v1/products`, **Then** the system returns an HTTP 200 response with a JSON collection of those products (each including `name`, `description`, `price`, `packageWeight` (integer grams, e.g. `500`), and `available`) and does not include any product marked unavailable.
2. **Given** the catalog contains products but none are marked as available, **When** a client requests `GET /api/v1/products`, **Then** the system returns an HTTP 200 response with an empty JSON collection.

---

### User Story 2 - View details of a single product (Priority: P2)

As a shopper, I want to retrieve details for a specific granola product by its identifier so that I can review its full information before deciding.

**Why this priority**: Product detail views are the natural next step after browsing and support clearer purchasing decisions.

**Independent Test**: Can be fully tested by requesting `GET /api/v1/products/{id}` with a numeric `Long` id and verifying returned fields and status codes for invalid format, not found/unavailable, and success cases.

**Acceptance Scenarios**:

1. **Given** a product exists and is marked as available, **When** a client requests `GET /api/v1/products/{id}` with that product’s numeric id, **Then** the system returns an HTTP 200 response with `name`, `description`, `price`, `packageWeight` (integer grams), and `available` true.
2. **Given** a product exists but is marked as unavailable, **When** a client requests `GET /api/v1/products/{id}` with that product’s numeric id, **Then** the system does not expose it through the public catalog read API and responds with HTTP 404.
3. **Given** no product exists for a valid numeric id, **When** a client requests `GET /api/v1/products/{id}`, **Then** the system responds with HTTP 404.
4. **Given** the path id is not a valid numeric `Long` format, **When** a client requests `GET /api/v1/products/{id}`, **Then** the system responds with HTTP 400 using the standard error response format.

---

### Edge Cases

- Requesting a product id that is not a valid numeric `Long` format for `GET /api/v1/products/{id}` MUST result in HTTP 400 with the standard error response body (not an unhandled server error).
- `GET /api/v1/products` MUST return a consistent response shape (a JSON array/collection) even when there are zero available products.
- If data contains unexpected missing required fields for a product that would otherwise be listed publicly, the system MUST treat this as a server/data integrity issue and respond with HTTP 5xx using the standard error response format (no partial/ambiguous product objects in a successful 200 response).
- Currency is BAM (KM) for all listed prices in this feature. API responses MUST return `price` as a JSON number with two decimal places (e.g. `13.00`), with no currency symbol in the value.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST persist product catalog information in a MySQL database.
- **FR-002**: The system MUST apply database schema changes using Flyway migrations (no manual, undocumented schema changes for shared environments).
- **FR-003**: The system MUST provide a read-only public REST API endpoint `GET /api/v1/products` to retrieve all available products (products where availability is true). Unavailable products MUST NOT appear in this response.
- **FR-004**: The system MUST provide a read-only public REST API endpoint `GET /api/v1/products/{id}` to retrieve a single product by its numeric identifier (`Long`).
- **FR-005**: Each product exposed by the public API MUST include: `name` (string), `description` (string), `price` (JSON number), `packageWeight` (integer, grams; e.g. `500` for 500 g), and `available` (boolean). No additional fields are exposed by this feature.
- **FR-006**: For `GET /api/v1/products/{id}`, if the product exists but is unavailable (`available` is false), the API MUST respond with HTTP 404 (treated as not available in the public catalog), consistent with FR-003.
- **FR-007**: Identifier and error behavior: for `GET /api/v1/products/{id}`, if `{id}` is not a valid numeric `Long`, the API MUST respond with HTTP 400. If the id is valid but no available product is found (missing or unavailable), the API MUST respond with HTTP 404. Successful reads return HTTP 200. Server-side failures return HTTP 5xx. All error responses MUST use the standard error response format defined in FR-008a.
- **FR-008**: Incoming request validation and error handling MUST follow the project constitution (validation at boundaries, centralized exception handling, consistent error responses).
- **FR-008a**: The API MUST use a consistent JSON error response structure for all error responses:
  - `timestamp` (string, ISO 8601 date-time)
  - `status` (number, HTTP status code)
  - `error` (string, short reason phrase or error type)
  - `message` (string, human-readable summary)
  - `path` (string, request path)
  - `errors` (array; for validation/field errors each item MUST include `field` and `message`; for non-validation errors this MAY be an empty array)
- **FR-009**: This feature MUST be read-only from the public API: no endpoints or behavior for creating, updating, or deleting products are in scope.
- **FR-010**: The system MUST NOT expose internal persistence/entity representations directly in public API responses; API responses MUST use explicit API-facing models (DTOs) per the constitution.
- **FR-011**: The system MUST NOT invent product information. Initial catalog content used for seeding or reference in this feature is limited to the six products listed in the Business context below; any additional products or fields beyond what is specified require explicit approval and MUST NOT be assumed.
- **FR-012**: Authentication, authorization, admin panel, shopping cart, orders, and payments are out of scope for this feature.
- **FR-013**: `price` MUST be represented as a monetary value in BAM (KM) for initial data. In API responses, `price` MUST be a JSON number serialized from a Java `BigDecimal` with exactly two decimal places (e.g. `13.00`, `16.00`). The currency symbol MUST NOT be included in the `price` value.

### Key Entities *(include if feature involves data)*

- **Product (catalog item)**: Represents a sellable granola item in the Treats by DI catalog. Conceptually includes: unique identifier exposed by the API as a numeric `Long` (`id`), `name`, `description`, `price` (BAM/KM for one package; API returns a JSON number with two decimal places, no currency symbol), `packageWeight` (integer grams, e.g. `500`), and `available` (boolean; only `true` items appear in public list and are retrievable by id). Relationships: none defined beyond listing/retrieval in this feature.

### Business context (authoritative for this feature)

- Treats by DI is an online shop for handmade granola products in Bosnia and Herzegovina (backend only; frontend is separate).
- Initial catalog (six products), all package weight **500 g**, prices in **BAM (KM)**:
  1. **Granola s orasima** — Description: “Zobene pahuljice, sjemenke lana, orasi, med, kokosovo ulje.” — 500 g — 13.00 KM
  2. **Granola s bademima i tamnom čokoladom** — Description: “Zobene pahuljice, sjemenke lana, bademi, komadići tamne čokolade, med i kokosovo ulje.” — 500 g — 16.00 KM
  3. **Granola s bademima, bijelom čokoladom i kokosom** — Description: “Zobene pahuljice, sjemenke lana, bademi, kokos, komadići bijele čokolade, med i kokosovo ulje.” — 500 g — 18.00 KM
  4. **Granola s bademima** — Description: “Zobene pahuljice, sjemenke lana, bademi, med, kokosovo ulje.” — 500 g — 14.00 KM
  5. **Granola s lješnjacima, narančom i tamnom čokoladom** — Description: “Zobene pahuljice, sjemenke lana, lješnjaci, ribana korica naranče, komadići tamne čokolade, kakao prah, med, kokosovo ulje.” — 500 g — 18.00 KM
  6. **Granola s pistacijama i brusnicama** — Description: “Zobene pahuljice, sjemenke lana, bundeve i suncokreta, pistacije, brusnice, med, kokosovo ulje.” — 500 g — 18.00 KM

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client can call `GET /api/v1/products` once and receive HTTP 200 with only available products (`available` true), each including `name`, `description`, `price` (JSON number, two decimals), `packageWeight` (integer grams), and `available`.
- **SC-002**: A client can call `GET /api/v1/products/{id}` once with a valid numeric id for an available product and receive HTTP 200 with the complete set of required fields.
- **SC-003**: For a valid numeric id that is missing or refers to an unavailable product, `GET /api/v1/products/{id}` returns HTTP 404 with the standard error response format and no product body.
- **SC-004**: For a non-numeric `{id}` on `GET /api/v1/products/{id}`, the API returns HTTP 400 with the standard error response format (`timestamp`, `status`, `error`, `message`, `path`, `errors`) and no server crash.
- **SC-005**: All catalog reads are satisfied from MySQL via the backend using Flyway-managed schema; no undocumented manual schema steps are required to run the feature in a controlled environment.

## Assumptions

- Public endpoints `GET /api/v1/products` and `GET /api/v1/products/{id}` are unauthenticated in this feature (no login required to read available products); any future restriction is out of scope.
- Availability is exposed as boolean `available`. Only products with `available` true are returned by the list endpoint and are retrievable by id; others behave as not present in the public catalog (404).
- Product id is a numeric `Long` in the API path. Invalid numeric format yields HTTP 400 (standard error body); valid numeric id with no available product yields HTTP 404.
- `packageWeight` is returned as an integer number of grams (e.g. `500`). For the initial dataset all values are `500`. Other units/normalization are out of scope unless specified later.
- Prices are in BAM (KM). API returns `price` as a JSON number from `BigDecimal` with two decimal places (e.g. `13.00`); no currency symbol in the value.
- Error responses follow the standard JSON structure in FR-008a for all error cases in this feature.
- No pagination, filtering, sorting, search, or localization requirements are included; the list endpoint returns all available products per FR-003.
- The six products in Business context are the only initial catalog entries for reference data; seeding strategy is a planning/implementation detail but MUST use Flyway and MUST NOT invent additional products.

## Out of Scope

- Product creation, editing, deletion, or any admin management APIs.
- Admin panel, authentication, or authorization flows.
- Shopping cart, checkout, orders, inventory reservations, or payments (cash/card design is governed elsewhere; not implemented here).
- Any fields beyond `name`, `description`, `price`, `packageWeight`, and `available` for this feature. (Note: `packageWeight` is grams as an integer.)
- Product images, categories/tags, allergens, nutritional facts, delivery conditions, or other marketing content unless explicitly specified later (and MUST NOT be invented).
- Performance targets beyond normal expectations for a small catalog, caching strategy, and rate limiting (unless required later by constitution/process).