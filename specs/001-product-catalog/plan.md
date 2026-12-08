# Implementation Plan: Product Catalog (Read-Only, Public API)

**Branch**: `001-product-catalog` | **Date**: 2026-12-08 | **Spec**: `specs/001-product-catalog/spec.md`

**Input**: Feature specification from `specs/001-product-catalog/spec.md`

## Summary

Deliver a read-only public REST API for the Treats by DI granola catalog (backend only): `GET /api/v1/products` returns only available products **ordered by id ascending**; `GET /api/v1/products/{id}` returns an available product by numeric `Long` id or appropriate 400/404 responses. Data is stored in MySQL, schema managed by Flyway. Persistence uses **Spring Data JPA** with an internal `ProductEntity` and `ProductRepository`; **DTOs remain at the API boundary** and **business logic in the Service layer** (supporting future administration). API responses use DTOs only (no JPA entities exposed), prices as JSON numbers from `BigDecimal` with two decimals (BAM/KM, no currency symbol) verified by tests, `packageWeight` as integer grams, availability as boolean `available`, and errors use a centralized consistent JSON structure.

## Technical Context

**Language/Version**: Java 25 (per constitution). **Spring Boot version**: verify Java 25 compatibility and select a stable compatible version when initializing the Maven project (do not assume); pin in `pom.xml`.  
**Primary Dependencies**: Spring Boot (verified compatible), Maven. Planned: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, Flyway integration for the chosen Boot version, MySQL JDBC driver, `spring-boot-starter-validation` if justified (optional). Testing deps: `spring-boot-starter-test` (JUnit 5/Mockito). **Testcontainers (MySQL)** added only if Docker is available and justified (documented) for DB integration tests.  
**Storage**: MySQL (relational); Flyway migrations: **V1** creates `products`, **V2** seeds exactly the six initial products with **explicit IDs 1–6**; future products use DB-generated IDs.  
**Testing**: **JUnit 5 and Mockito** for unit and web-layer tests. **Testcontainers with MySQL** for database integration tests when Docker is available (add only necessary dependency, documented). Include a test verifying serialized `price` JSON has two decimal places (e.g. `13.00`).  
**Target Platform**: Linux/server-side backend (HTTP REST).  
**Project Type**: Backend web service (separate frontend repo; this repo is backend only).  
**Performance Goals**: Small catalog (initially 6 items); no explicit latency/SLA beyond normal expectations (per spec).  
**Constraints**: No new technologies/dependencies without justification (constitution). No product data invented. No admin/auth/cart/orders/payments in this feature. Read-only public API. DTOs only at API boundary; business logic in Service layer.  
**Scale/Scope**: Initial catalog of 6 granola products (all 500 g, BAM/KM). No pagination/filtering/sorting/search/localization in this feature; list returns available products **ordered by id ascending**.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

From `.specify/memory/constitution.md` (v1.0.0), the following gates apply to this feature:

- **Layered architecture (I)**: Controller → Service → Repository (Spring Data JPA); controllers only HTTP concerns, no business rules in controllers. **Gate: PASS by design.**
- **Service-layer business logic (II)**: Availability filtering, “unavailable or missing => 404 in public context”, and ordering (`id` ascending for list) live in Service (or documented domain rules), not controllers. **Gate: PASS by design.**
- **DTOs only at API boundary (III, FR-010)**: Public responses use explicit API DTOs; JPA entities not exposed. Mapping explicit. **Gate: PASS by design.**
- **REST conventions & HTTP semantics (IV)**: `GET /api/v1/products`, `GET /api/v1/products/{id}`; 200/400/404/5xx as specified; consistent error body (FR-008a). **Gate: PASS by spec.**
- **Validation & centralized error handling (V)**: Centralized exception handler for consistent error JSON; invalid `Long` path mapped to 400 (not 500). **Gate: design requires handler; implementation must verify.**
- **Testing (VI)**: JUnit 5 + Mockito for unit/web-layer; Testcontainers + MySQL for DB integration tests when Docker available (justified). Include test for serialized `price` two-decimal JSON output. **Gate: required in implementation/tasks.**
- **Security & sensitive data (VII)**: Public unauthenticated reads; no secrets/log leakage of sensitive internals. **Gate: PASS for scope.**
- **Flyway migrations (VIII)**: V1 creates schema, V2 seeds exactly six products with explicit IDs 1–6; future IDs generated. No manual ad-hoc schema changes. **Gate: must be satisfied in implementation.**
- **Simplicity (IX)**: No extra tech/deps without justification (Testcontainers requires justification). **Gate: track in Complexity Tracking if added.**
- **Payment design note (X)**: Out of scope. **Gate: PASS.**
- **Stack constraints**: Java 25, Spring Boot (version verified for Java 25), MySQL, Maven, Flyway, REST, DTOs. **Gate: aligns with plan (version verification pending at init).**

**Pre-Phase 0 gate status**: No constitution violations anticipated if the above are followed. Any deviation must be justified in Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/001-product-catalog/
├── plan.md              # This file
├── research.md          # Phase 0 output (to be created)
├── data-model.md        # Phase 1 output (to be created)
├── quickstart.md        # Phase 1 output (to be created)
├── contracts/           # Phase 1 output (to be created)
│   └── openapi.yaml     # (or equivalent) API contract for the two endpoints
└── tasks.md             # Phase 2 output (/speckit.tasks, not created here)
```

### Source Code (repository root)

This repository is a backend service. Expected Maven/Spring Boot layout (concrete paths to be confirmed/created during implementation):

```text
src/
├── main/
│   ├── java/            # e.g. com.treatsbydi.backend (package root TBD)
│   │   ├── controller/  # HTTP only
│   │   ├── service/     # business logic (availability, ordering)
│   │   ├── repository/  # Spring Data JPA repositories
│   │   ├── dto/         # API DTOs only (responses for this feature)
│   │   ├── entity/      # JPA entities (internal only; never exposed)
│   │   └── exception/   # centralized error handling / API error model
│   └── resources/
│       ├── application*.properties|yml
│       └── db/migration/
│           ├── V1__create_products.sql   # (example naming) creates products table
│           └── V2__seed_initial_products.sql  # seeds exactly 6 products with IDs 1–6
└── test/
    └── java/            # JUnit 5 + Mockito unit/web tests; Testcontainers MySQL integration tests when Docker available
```

**Structure Decision**: Single backend Maven/Spring Boot project at repository root (`src/main/java`, `src/main/resources`, `src/test/java`). No frontend/mobile code in this repo. Project initialization (Maven/Spring Boot) is not done here; when done it must verify Spring Boot compatibility with Java 25 and justify any added dependencies (including Testcontainers).

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Adding Testcontainers (MySQL) test dependency (if used) | Validate Flyway V1/V2 and JPA queries against real MySQL in integration tests | Mock-only tests do not verify MySQL schema/migration behavior; H2/in-memory alternatives can diverge from MySQL and were not chosen without explicit justification |