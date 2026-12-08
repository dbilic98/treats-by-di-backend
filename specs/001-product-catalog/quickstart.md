# Quickstart (Validation Guide): Product Catalog

**Feature**: `specs/001-product-catalog/spec.md`  
**Date**: 2026-12-08  
**Audience**: Developers validating the read-only Product Catalog API after implementation.

This guide is a **validation/run guide**, not implementation instructions. It references design artifacts instead of duplicating them.

## References

- Feature spec: `specs/001-product-catalog/spec.md`
- Implementation plan: `specs/001-product-catalog/plan.md`
- Data model (conceptual): `specs/001-product-catalog/data-model.md`
- API contract (OpenAPI): `specs/001-product-catalog/contracts/openapi.yaml`
- Constitution (governance): `.specify/memory/constitution.md`

## Prerequisites (expected)

- Java **25** (per constitution)
- **Maven** (per constitution)
- A running **MySQL** instance reachable by the backend
- **Flyway** migrations applied by the application on startup (or equivalent controlled process) as designed
- Backend configured with database credentials via environment/secure config (no secrets in repo)

### Java 25 environment setup

The repo pins Java 25 in `.sdkmanrc` (`java=25.0.5.1-tem`, `maven=3.9.10`). Pick whichever option matches your setup; both are scoped to this repo and avoid re-exporting `JAVA_HOME` by hand.

**Option A — SDKMAN (reproducible, downloads the pinned JDK if missing):**

```bash
cd <repo-root>
sdk env install   # first time only; installs the versions pinned in .sdkmanrc
sdk env           # activates them for the current shell
java -version     # expect: openjdk version "25.x"
mvn -v            # expect: Java version: 25.x
```

Optional: set `sdkman_auto_env=true` in `$SDKMAN_DIR/etc/config` so entering this directory activates the pinned JDK automatically.

**Option B — source the helper (uses an already-installed JDK 25, e.g. Temurin):**

```bash
cd <repo-root>
source scripts/java-env.sh   # resolves JDK 25, exports JAVA_HOME and PATH
java -version                 # expect: openjdk version "25.x"
```

The helper looks for JDK 25 in SDKMAN candidates, then macOS `/usr/libexec/java_home -v 25`, then an existing `JAVA_HOME`, and exits with a clear error if none is found. The exports last for the current shell only; re-source it in each new shell.

> Exact run commands depend on the final Spring Boot application name and properties; adjust to the repo’s `README` or application config once initialized.

## Expected configuration (high level)

- Datasource points to MySQL.
- Flyway enabled and pointing to `db/migration` (or project-standard location).
- Server context/path so endpoints are reachable at:
  - `GET /api/v1/products`
  - `GET /api/v1/products/{id}`

## Validation scenarios

### 1) List available products (200)

**Request**
- Method: `GET`
- URL: `/api/v1/products`

**Expected**
- HTTP `200`
- Body is a JSON array (empty array `[]` is valid if no available products exist)
- Each item includes: `id`, `name`, `description`, `price`, `packageWeight`, `available`
- `price` is a JSON number with two decimal places (e.g. `13.00`)
- `packageWeight` is an integer (grams), e.g. `500`
- `available` is `true` for every returned item
- No unavailable products are included

### 2) Get an available product by id (200)

**Request**
- Method: `GET`
- URL: `/api/v1/products/{id}` where `{id}` is a valid numeric `Long` for an available product

**Expected**
- HTTP `200`
- Body includes the same fields as above for that product

### 3) Invalid id format (400)

**Request**
- Method: `GET`
- URL: `/api/v1/products/abc` (or any non-numeric path segment for this route)

**Expected**
- HTTP `400`
- JSON error body matches the standard structure in `contracts/openapi.yaml` (`ErrorResponse`): includes `timestamp`, `status`, `error`, `message`, `path`, `errors` (array; may be empty)

### 4) Missing or unavailable product (404)

**Requests**
- `GET /api/v1/products/999999` (valid numeric id, not present), and/or
- `GET /api/v1/products/{id}` for an id that exists but is not available

**Expected**
- HTTP `404`
- JSON error body matches `ErrorResponse` in the contract

### 5) Data integrity / server errors (5xx) — behavior check

If the system encounters unexpected server-side failures for these reads, it must return HTTP `5xx` with the same `ErrorResponse` shape (no stack traces or secrets in the response body). This is a design requirement; verify via controlled fault testing only in an appropriate test environment.

## Quick smoke test (examples)

Use any HTTP client (e.g. `curl`). Replace host/port as appropriate:

```bash
curl -sS "http://localhost:8080/api/v1/products"
curl -sS "http://localhost:8080/api/v1/products/1"
curl -sS -i "http://localhost:8080/api/v1/products/abc"
```

Compare responses against `specs/001-product-catalog/contracts/openapi.yaml`.

## Notes

- These endpoints are **unauthenticated** in this feature (per spec).
- This feature is **read-only**: no POST/PUT/PATCH/DELETE endpoints exist.