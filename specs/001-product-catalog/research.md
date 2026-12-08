# Phase 0 Research: Product Catalog (Read-Only, Public API)

**Feature**: `specs/001-product-catalog/spec.md`  
**Date**: 2026-12-08  
**Purpose**: Resolve planning unknowns before design (Phase 1). All decisions must align with the project constitution.

## 1) Project initialization (Maven + Spring Boot)

- **Decision**: Use a standard Maven Spring Boot project at repo root (`pom.xml`, `src/main/java`, `src/main/resources`, `src/test/java`). Target **Java 25**. When initializing the Maven project, **verify Java 25 compatibility and select a stable compatible Spring Boot version** (do not assume a version). Pin the verified version in `pom.xml` and document the choice in the implementation PR/notes.
- **Rationale**: Constitution mandates Java 25, Spring Boot, Maven, MySQL, Flyway. A standard layout keeps Controller/Service/Repository boundaries obvious. Version must be confirmed against the actual Java 25 toolchain/environment.
- **Alternatives considered**: Gradle — rejected (constitution requires Maven). Multi-module layout now — rejected (YAGNI; single backend module is sufficient for this feature).

## 2) Spring dependencies (minimal set)

- **Decision (planned, updated)**: Use **Spring Data JPA** for persistence (`spring-boot-starter-data-jpa`) together with an internal `ProductEntity` and `ProductRepository`. Keep DTOs at the API boundary and business logic in the Service layer. This choice also supports future product administration (writes) with less rework than a JDBC-only approach.
- Include only what is needed, justified if added:
  - `spring-boot-starter-web` (REST controllers)
  - `spring-boot-starter-validation` (bean validation at boundaries; may be included as standard practice; if omitted, bad path types and error mapping must still be handled centrally)
  - `spring-boot-starter-data-jpa`
  - Flyway integration appropriate for the verified Spring Boot version (e.g. `flyway-core` and MySQL support as provided by the BOM/integration)
  - MySQL JDBC driver (e.g. `com.mysql:mysql-connector-j`)
  - Test: `spring-boot-starter-test` (JUnit 5, Mockito support as used by Spring Boot)
  - **Testcontainers (MySQL)** for database integration tests **only if the required Docker environment is available**; add only the necessary test dependency (e.g. Testcontainers BOM/module for MySQL/JUnit Jupiter as appropriate) and **document justification** in the implementation PR (database integration confidence for schema + queries). If Docker is unavailable in a given environment, that constraint must be called out; unit/web-layer tests with JUnit 5 + Mockito remain required.
- **Rationale**: Minimize dependencies (constitution IX) while matching the stated persistence choice and future admin needs. Manual mapping is fine for one DTO.
- **Alternatives considered**: JDBC-only for this single read-only entity — rejected in favor of Spring Data JPA per decision (better alignment with future administration). MapStruct/OpenAPI codegen runtime deps — not required now.

## 3) Persistence model (internal only)

- **Decision**: Use **Spring Data JPA** with an internal JPA entity (e.g. `ProductEntity`) mapped to table `products` with fields: id (`Long`), name, description, price (decimal), package weight in grams (`Integer`/int), availability flag mapped to API `available` (boolean). Define a `ProductRepository` (Spring Data repository). Keep **DTOs at the API boundary** and **business logic in the Service layer**: repositories perform data access; services enforce rules (e.g. only `available == true` for public reads, map entities to response DTOs). Service/repository methods should be read-oriented for this feature but the model supports future administration.
- **Rationale**: Constitution III and FR-010 require DTOs at API boundary; entities must not be exposed. JPA + Spring Data chosen to support future product administration.
- **Alternatives considered**: JDBC/projections only — rejected per decision. Letting controllers touch repositories directly — rejected (violates layered architecture).

## 4) Database schema & migrations (Flyway)

- **Decision**: Use Flyway migrations under `src/main/resources/db/migration`.
  - **V1**: creates the `products` table (e.g. `BIGINT` primary key, `VARCHAR`/`TEXT` for name/description, `DECIMAL(10,2)` for price, `INT` for package weight in grams, boolean/tinyint for availability), with appropriate constraints/nullability for fields required by the API/data model.
  - **V2**: inserts **exactly** the six initial products from the approved specification (no additional products). Use **explicit IDs 1–6** for these initial rows. **Future products MUST use database-generated IDs** (do not reuse or depend on manual ID assignment for new rows beyond this seed).
- **Rationale**: Constitution VIII requires Flyway for all schema changes. Explicit IDs for the fixed initial set make references and tests reproducible; generated IDs remain the default going forward (supports future admin features).
- **Alternatives considered**: Auto-generated IDs for seed rows — possible but less explicit; rejected in favor of fixed IDs 1–6 for the initial catalog. Seeding via `CommandLineRunner` only — discouraged; Flyway is clearer and reviewable.

## 5) API error handling (centralized, FR-008a)

- **Decision**: Implement a centralized exception handler (e.g. Spring `@RestControllerAdvice`) that always returns the JSON structure:
  - `timestamp` (ISO 8601), `status`, `error` (reason phrase or short type), `message`, `path`, `errors` (array of `{ "field", "message" }`, empty when not applicable).
- Map cases:
  - Invalid path variable type for `id` (non-numeric) → HTTP 400, `errors` may be empty or include a note; message should be clear and not leak internals.
  - Resource not found / unavailable treated as not found in public API → HTTP 404.
  - Bean validation failures (if used later) → HTTP 400 with `errors` populated.
  - Unexpected exceptions → HTTP 500, generic message; do not expose stack traces/secrets.
- **Rationale**: FR-008a and constitution V require consistent, centralized handling.
- **Alternatives considered**: Per-controller try/catch — rejected (inconsistent, violates constitution).

## 6) JSON serialization details

- **Decision**:
  - `price`: keep **`BigDecimal`** in Java/DTOs and ensure the serialized JSON number retains **exactly two decimal places** (e.g. `13.00`). Configure Jackson so output is deterministic (e.g. customize `ObjectMapper`/serializer behavior or apply a consistent approach such as `@JsonFormat`/serialization configuration appropriate for numeric output with scale). Do **not** return price as a string.
  - Add/maintain a **test that verifies the actual serialized JSON output** for `price` (e.g. MockMvc/web-layer test asserting the response body contains `13.00` style formatting for the example case), so regressions in serialization are caught.
  - `packageWeight`: integer grams in DTO/JSON (number). No unit string.
  - `available`: boolean JSON field named `available`.
  - Property naming: use explicit DTO field names matching spec (`name`, `description`, `price`, `packageWeight`, `available`). Default Jackson naming (no special strategy) is fine unless project standard says otherwise.
- **Rationale**: Matches spec FR-005, FR-013 and Assumptions; explicit test protects the contract.
- **Alternatives considered**: Returning price as string — rejected (spec requires JSON number with two decimals).

## 7) Endpoint behavior details

- **Decision**:
  - `GET /api/v1/products`: service returns products where `available == true`, **ordered by `id` ascending** for consistent, predictable results.
  - `GET /api/v1/products/{id}`: path variable typed as `Long` in controller. Non-numeric → Spring binding/conversion failure results in 400 via centralized handler. Service returns not found if absent or if `available == false` → controller maps to 404.
- **Rationale**: Spec states 400/404 rules; deterministic ordering improves client/tests stability.

## 8) Testing strategy (minimum)

- **Decision**:
  - **Unit and web-layer tests**: use **JUnit 5 and Mockito**.
    - **Service (unit)**: JUnit 5 + Mockito. Test: returns only available products **ordered by id ascending**; returns empty list when none available; returns product when available; returns not-found when missing or unavailable.
    - **Web layer (MockMvc/controller slice as appropriate)**: verify HTTP status codes and JSON shape for 200 list, 200 single, 400 invalid id, 404 not found/unavailable. Assert error JSON structure fields per FR-008a. Include a test that verifies **serialized `price` output retains two decimal places** (e.g. `13.00`) in the JSON response.
  - **Database integration tests**: use **Testcontainers with MySQL** for integration tests that validate persistence/migrations/query behavior against a real MySQL instance, **provided the required Docker environment is available**. Add only the necessary Testcontainers test dependency and **document its justification** (confidence in Flyway migrations V1/V2 and JPA repository queries against MySQL). If Docker is not available in an environment, document that limitation; do not substitute an unrelated in-memory DB for MySQL-specific behavior without explicit justification.
- **Rationale**: Constitution VI requires JUnit 5 + Mockito and coverage of critical behaviors; the stated choice adds MySQL-backed integration confidence via Testcontainers when feasible.
- **Alternatives considered**: Mocked repository only for all DB concerns — insufficient alone to validate Flyway + MySQL mapping; Testcontainers preferred when Docker is available.

## 9) Seed data for the six products

- **Decision**: Apply seed data via Flyway **V2** migration (e.g. `V2__seed_initial_products.sql`) inserting **exactly** the six products from the spec: names and Bosnian descriptions as written, prices `13.00, 16.00, 18.00, 14.00, 18.00, 18.00` (BAM/KM), `package_weight_grams = 500`, `available = true`. Use **explicit IDs 1–6** for these rows. **Future products must use database-generated IDs.** Do not add any other products.
- **Rationale**: Spec requires not inventing data; Flyway is the mandated mechanism for schema/data changes in a controlled way.
- **Alternatives considered**: Manual SQL outside Flyway — forbidden by constitution. Auto IDs for seed — rejected for this fixed initial set in favor of explicit 1–6.