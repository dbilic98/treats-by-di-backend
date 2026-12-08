# Tasks: Product Catalog (Read-Only, Public API)

**Input**: Design documents from `specs/001-product-catalog/`  
**Prerequisites**: `plan.md` (required), `spec.md` (required), `research.md`, `data-model.md`, `contracts/openapi.yaml`, `quickstart.md`

**Tests**: Included per `research.md` (JUnit 5 + Mockito for unit/web-layer; Testcontainers + MySQL for DB integration tests when Docker available). Include tests that verify availability filtering, 400/404 behavior, list ordering by id asc, and serialized `price` with two decimal places (e.g. `13.00`).

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (e.g. US1, US2). Setup/Foundational/Polish have no story label.
- Include exact file paths in descriptions.

## Path Conventions

- Single backend Maven/Spring Boot project at repo root: `pom.xml`, `src/main/java/...`, `src/main/resources/...`, `src/test/java/...`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure. In T001, verify the installed Java 25 toolchain (`java -version`/equivalent) is available, verify Spring Boot compatibility with Java 25, select and pin a stable compatible Spring Boot version in `pom.xml` (do not assume). Do not assume Java 25 is installed.

- [X] T001 Create Maven Spring Boot project skeleton at repo root (`pom.xml`, `src/main/java`, `src/main/resources`, `src/test/java`) with base package `com.treatsbydi.catalog`; verify installed Java 25 (`java -version` or equivalent) and Spring Boot compatibility with Java 25, select a stable compatible Spring Boot version, and pin it in `pom.xml` (do not assume Java 25 or any Boot version)
- [X] T002 Configure project dependencies in `pom.xml`: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, Flyway integration for the pinned Spring Boot version, MySQL JDBC driver (`com.mysql:mysql-connector-j`), `spring-boot-starter-test`; optionally `spring-boot-starter-validation` only if justified (document if added). This task edits `pom.xml` only.
- [X] T003 Before modifying `pom.xml`, check Docker availability by running `docker info` (or equivalent). If Docker is not available, do **not** add Testcontainers dependencies and record that limitation (no Testcontainers tasks T012/T015/T021 will be executed). If Docker is available, add only the necessary Testcontainers MySQL test dependency to `pom.xml` (JUnit Jupiter integration as appropriate) and document justification in PR/notes. Depends on T002 (`pom.xml`); do not run in parallel with T002.
- [X] T004 [P] Create base package directories under `src/main/java/com/treatsbydi/catalog/` (`controller`, `service`, `repository`, `dto`, `entity`, `exception`) and matching test roots under `src/test/java/com/treatsbydi/catalog/` (separate from `pom.xml` edits in T002/T003)
- [X] T005 Configure application configuration in `src/main/resources/application.yml` (datasource placeholders, JPA/Flyway settings) with secrets via environment variables (no secrets committed)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete. Sequence: V1 migration before any DB usage; JPA entity before repository implementation; V1 before V2 seed migration.

- [X] T006 Create Flyway migration `src/main/resources/db/migration/V1__create_products_table.sql` defining table `products` per `data-model.md` (Product entity persistence): `id BIGINT AUTO_INCREMENT PRIMARY KEY`, `name VARCHAR(255) NOT NULL`, `description TEXT NOT NULL`, `price DECIMAL(10,2) NOT NULL`, `package_weight_grams INT NOT NULL`, `available BOOLEAN NOT NULL` (no foreign keys). Must exist before repository/entity integration against the database.
- [X] T007 Create JPA entity `src/main/java/com/treatsbydi/catalog/entity/ProductEntity.java` mapped to `products` with fields constrained by `data-model.md` (`Product.id`, `Product.name`, `Product.description`, `Product.price`, `Product.packageWeight` as grams column `package_weight_grams`, `Product.available`); keep entity internal (not exposed by API). Depends on T006.
- [X] T008 Create Spring Data repository `src/main/java/com/treatsbydi/catalog/repository/ProductRepository.java` for `ProductEntity` with read-oriented methods that support retrieving available products ordered by `id` ascending (e.g. derived query or `@Query`) for public list behavior per `spec.md`/`plan.md`. Depends on T007.
- [X] T009 [P] Create API error response model `src/main/java/com/treatsbydi/catalog/exception/ApiErrorResponse.java` matching `contracts/openapi.yaml` (`ErrorResponse`: `timestamp`, `status`, `error`, `message`, `path`, `errors`) and a field error model (e.g. `src/main/java/com/treatsbydi/catalog/exception/FieldError.java` or nested type) matching `FieldError` (`field`, `message`); `errors` is an array (empty when not applicable).
- [X] T010 Implement centralized exception handler `src/main/java/com/treatsbydi/catalog/exception/GlobalExceptionHandler.java` returning `ApiErrorResponse` for validation/bind/type mismatch (invalid `Long` path variable → HTTP 400), not-found cases mapped to HTTP 404, and unexpected errors to HTTP 500 (no stack traces/secrets); ensure `errors` is an empty array when not applicable.
- [X] T011 Create Flyway migration `src/main/resources/db/migration/V2__seed_initial_products.sql` inserting exactly the six products from `data-model.md` (and `spec.md`) with **explicit IDs 1–6**, `package_weight_grams = 500`, `available = true`, prices `13.00,16.00,18.00,14.00,18.00,18.00` (BAM/KM); **future products must use DB-generated IDs** (do not add other rows). Depends on T006 (table must exist).
- [X] T012 If Testcontainers MySQL was added in T003 (Docker available), create Testcontainers MySQL integration test scaffold/config in `src/test/java/com/treatsbydi/catalog/support/MySqlTestContainersConfig.java` (or an equivalent clearly named test support class/file under `src/test/java/com/treatsbydi/catalog/`) that documents Docker requirement and wires the MySQL container for integration tests; if Docker was not available in T003, do **not** execute this task and do not create Testcontainers integration tests (unit and web-layer tests remain mandatory). Depends on T003.

**Checkpoint**: Foundation ready — user story implementation can begin.

---

## Phase 3: User Story 1 - Browse available granola products (Priority: P1) 🎯 MVP

**Goal**: `GET /api/v1/products` returns only available products (`available true`) ordered by `id` ascending as a JSON array (empty array allowed), using DTOs only.

**Independent Test**: Call `GET /api/v1/products`; verify HTTP 200, only available items returned, each includes `name`, `description`, `price` (JSON number with two decimals), `packageWeight` (integer grams), `available`, and ordering by `id` asc. (See `specs/001-product-catalog/quickstart.md` scenario 1.)

### Tests for User Story 1 (required by plan)

- [X] T013 [P] [US1] Unit test in `src/test/java/com/treatsbydi/catalog/service/ProductServiceTest.java` (JUnit 5 + Mockito): test service behavior and entity→`ProductResponse` mapping for `ProductEntity` fields constrained by `data-model.md` (`Product.id`, `Product.name`, `Product.description`, `Product.price`, `Product.packageWeight`, `Product.available`). Verify it returns only available products ordered by `id` asc and returns an empty list when none available. Do **not** claim mocked repository behavior alone proves real MySQL filtering/sorting.
- [X] T014 [P] [US1] Web-layer test in `src/test/java/com/treatsbydi/catalog/controller/ProductControllerTest.java` (MockMvc): `GET /api/v1/products` returns 200 with a JSON array. Assert the **actual serialized JSON text** for `price` contains a two-decimal value such as `"price":13.00` in form (e.g. `13.00`) and is **not** `13.0` or `13`. Assert fields present per `contracts/openapi.yaml` (`ProductResponse`: `id`, `name`, `description`, `price`, `packageWeight`, `available`).
- [X] T015 [P] [US1] If Testcontainers MySQL was enabled in T003, add Testcontainers MySQL integration test in `src/test/java/com/treatsbydi/catalog/repository/ProductRepositoryIntegrationTest.java`: against a real MySQL database (with Flyway V1/V2 applied as configured), explicitly verify the **actual MySQL query behavior** used by `ProductRepository` for the list path: filtering `available = true` and ordering results by `id ASC`. Also verify the empty-list case when no available rows exist. Run only when Docker is available. If Testcontainers was not enabled in T003, skip this task (do not invent an alternative DB base).

### Implementation for User Story 1

- [X] T016 [P] [US1] Create response DTO `src/main/java/com/treatsbydi/catalog/dto/ProductResponse.java` with API fields per `contracts/openapi.yaml` (`ProductResponse`: `id` Long, `name` String, `description` String, `price` `BigDecimal`, `packageWeight` Integer grams, `available` boolean) and JSON `price` configured for two-decimal numeric output consistent with `data-model.md` (`Product.price`).
- [X] T017 [US1] Implement service method in `src/main/java/com/treatsbydi/catalog/service/ProductService.java` to load available products ordered by `id` ascending via `ProductRepository` and map entities to `ProductResponse` (business logic in service; no JPA entities exposed). Depends on T008, T016.
- [X] T018 [US1] Implement controller `src/main/java/com/treatsbydi/catalog/controller/ProductController.java` with `GET /api/v1/products` returning HTTP 200 and a JSON array of `ProductResponse`; delegate to `ProductService`. Depends on T017.

**Checkpoint**: US1 is independently testable via `GET /api/v1/products`.

---

## Phase 4: User Story 2 - View details of a single product (Priority: P2)

**Goal**: `GET /api/v1/products/{id}` returns 200 for an available product (by numeric `Long`), 400 for invalid non-numeric id, 404 for missing or unavailable product, using the standard `ApiErrorResponse` (`contracts/openapi.yaml`).

**Independent Test**: Call `GET /api/v1/products/{id}` for valid available id (200), invalid id like `abc` (400 with standard error JSON), and missing/unavailable id (404). (See `specs/001-product-catalog/quickstart.md` scenarios 2–4.)

### Tests for User Story 2 (required by plan)

- [X] T019 [P] [US2] Unit test in `src/test/java/com/treatsbydi/catalog/service/ProductServiceTest.java`: returns product (mapped to `ProductResponse`) when present and `available == true` per `data-model.md`; returns not-found when missing; returns not-found when present but `available == false`. Do not rely on mocked repository alone to prove MySQL semantics.
- [X] T020 [P] [US2] Web-layer test in `src/test/java/com/treatsbydi/catalog/controller/ProductControllerTest.java` (MockMvc): `GET /api/v1/products/1` returns 200 with `ProductResponse` shape per `contracts/openapi.yaml`; `GET /api/v1/products/abc` returns 400 with `ApiErrorResponse` fields (`timestamp`, `status`, `error`, `message`, `path`, `errors`); `GET /api/v1/products/999999` returns 404 with `ApiErrorResponse` fields.
- [X] T021 [P] [US2] If Testcontainers MySQL was enabled in T003, extend `src/test/java/com/treatsbydi/catalog/repository/ProductRepositoryIntegrationTest.java` (or the existing Testcontainers integration test class for repositories) to verify against real MySQL: behavior for lookup of an available row vs a missing id vs an id that exists but `available == false` is observable via repository/service assumptions as exercised in integration context (documented). Run only when Docker is available. If Testcontainers was not enabled in T003, skip this task.

### Implementation for User Story 2

- [X] T022 [US2] Add service method in `src/main/java/com/treatsbydi/catalog/service/ProductService.java` to fetch by id via `ProductRepository` and return `ProductResponse` only if found and `available == true`; otherwise signal not found (HTTP 404). Depends on T017 patterns and T008.
- [X] T023 [US2] Add controller handler in `src/main/java/com/treatsbydi/catalog/controller/ProductController.java` for `GET /api/v1/products/{id}` with path variable `Long`, mapping not-found to HTTP 404 and relying on `GlobalExceptionHandler` (`src/main/java/com/treatsbydi/catalog/exception/GlobalExceptionHandler.java`) for type mismatch → HTTP 400. Depends on T022.

**Checkpoint**: US1 and US2 both work independently.

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories.

- [X] T024 [P] Perform a final check in `pom.xml` that Java 25 toolchain intent is documented/pinned appropriately and that the chosen stable Spring Boot version (verified in T001) remains pinned; document any dependency justifications (including Testcontainers decision) in `pom.xml` comments or repo docs as appropriate (do not repeat the initial Java 25/Spring Boot selection work already done in T001).
- [X] T025 Run through validation scenarios listed in `specs/001-product-catalog/quickstart.md` (list available products, get by id, invalid id `abc` → 400, missing/unavailable id → 404) against a running app with Flyway V1/V2 applied; record outcomes (pass/fail notes) in commit/PR notes or a short note alongside the run (no new application code required for this task). (Verified 2026-12-08: `docker compose up -d` MySQL `treats-by-di-mysql` healthy; `mvn -q spring-boot:run` started, Flyway applied V1/V2, seeded 6 rows. `GET /api/v1/products` → 200 JSON array (6 items), `price` two-decimal strings in JSON (e.g. `13.00`), `packageWeight` 500, `available` true, ordered by id. `GET /api/v1/products/1` → 200. `GET /api/v1/products/abc` → 400 with `ErrorResponse` (`timestamp,status,error,message,path,errors[]`). `GET /api/v1/products/999999` → 404 with `ErrorResponse`.)
- [X] T026 Review implementation against `.specify/memory/constitution.md` and relevant application files (`src/main/java/com/treatsbydi/catalog/**`, `src/main/resources/db/migration/V1__create_products_table.sql`, `src/main/resources/db/migration/V2__seed_initial_products.sql`, `pom.xml`, tests under `src/test/java/com/treatsbydi/catalog/**`) for: layered boundaries (Controller/Service/Repository), no JPA entities in API responses, centralized `ApiErrorResponse`/handler behavior, no invented product data, and Flyway-only schema changes.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: No dependencies — start immediately.
- **Phase 2 (Foundational)**: Depends on Phase 1 — **blocks all user stories**.
- **Phase 3 (US1)**: Depends on Phase 2 (and on T006/T007/T008/T009/T010/T011/T016/T017/T018 chain as written).
- **Phase 4 (US2)**: Depends on Phase 2 and on US1 service/controller foundations being in place as specified (T022 depends on T017 patterns/T008; T023 depends on T022). Sequencing after US1 is recommended to reduce file conflicts in `ProductService.java`/`ProductController.java`.
- **Phase 5 (Polish)**: Depends on desired user stories being complete.

### Key sequencing rules (explicit)

- **V1 before DB usage**: `V1__create_products_table.sql` (T006) must exist before implementing repository/entity integration that assumes the table (T007 onward).
- **Entity before repository**: `ProductEntity.java` (T007) before `ProductRepository.java` (T008).
- **V1 before V2**: `V1__create_products_table.sql` (T006) before `V2__seed_initial_products.sql` (T011).
- **Testcontainers gating**: T003 runs `docker info` first. If Docker unavailable, do not add Testcontainers deps and **do not execute** T012, T015, T021 (unit and web-layer tests remain mandatory). If Docker available, T012 depends on T003; T015/T021 are conditional on T003 enabling Testcontainers.

### User Story Dependencies

- **US1 (P1)**: After Foundational only; no dependency on US2.
- **US2 (P2)**: After Foundational only; builds on same code areas as US1 (independently testable by criteria above).

### Parallel Opportunities (updated)

- **Phase 1**: T004 is `[P]` (creates directories/files outside `pom.xml`). T003 is **not** parallel with T002 (edits `pom.xml`, depends on T002). T005 can follow after T002/T003 as appropriate (separate file `application.yml`).
- **Phase 2**: T009 is `[P]` (exception model files). T012 is conditional and depends on T003 (not run in parallel as a “do it now” if Docker absent). T006→T007→T008 and T006→T011 are sequential chains; T009/T010 can be worked in parallel with those chains when file ownership differs, but keep changes consistent with `contracts/openapi.yaml`.
- **Phase 3 (US1)**: T013, T014 are `[P]` (different test files). T015 is `[P]` only if executed (conditional on Testcontainers enabled) and touches `src/test/java/.../repository/ProductRepositoryIntegrationTest.java`. T016 is `[P]` relative to starting other US1 implementation only if coordinated carefully; note T017 depends on T008 and T016.
- **Phase 4 (US2)**: T019, T020 are `[P]` (different test files: service test vs controller test). T021 conditional on Testcontainers enabled (`ProductRepositoryIntegrationTest.java` or designated integration test class). T022 then T023 are sequential (same service/controller files).
- **Phase 5**: T024, T025 are `[P]` (different artifacts: `pom.xml`/docs notes vs `quickstart.md` run notes).

**Avoid same-file conflicts in parallel examples**: do not run parallel tasks that both edit `pom.xml`, or both edit the same Java test/class file at the same time.

---

## Parallel Example: User Story 1

```text
# Parallel test tasks (different files), only if applicable:
T013: src/test/java/com/treatsbydi/catalog/service/ProductServiceTest.java
T014: src/test/java/com/treatsbydi/catalog/controller/ProductControllerTest.java
T015: src/test/java/com/treatsbydi/catalog/repository/ProductRepositoryIntegrationTest.java (only if Testcontainers enabled in T003)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup (T001–T005)  
2. Complete Phase 2: Foundational (T006–T012; skip T012/Testcontainers execution if Docker unavailable)  
3. Complete Phase 3: User Story 1 (T013–T018)  
4. **STOP and VALIDATE**: Test US1 independently (`GET /api/v1/products`) per `specs/001-product-catalog/quickstart.md`  
5. Demo/deploy if ready

### Incremental Delivery

1. Setup + Foundational → foundation ready  
2. Add US1 → validate independently → MVP  
3. Add US2 → validate independently → extend API  
4. Polish (T024–T026) → quickstart validation and constitution compliance review

---

## Notes

- Constrained fields are defined in `specs/001-product-catalog/data-model.md` (`Product.*`) and API shapes in `specs/001-product-catalog/contracts/openapi.yaml` (`ProductResponse`, `ErrorResponse`). Tasks cite these artifacts; do not duplicate canonical constraint prose in task bodies beyond what is necessary.
- `[P]` tasks = different files and no unfinished dependencies on the same step; avoid parallel edits to the same file.
- `[US1]`/`[US2]` labels map tasks to user stories from `specs/001-product-catalog/spec.md`.
- Avoid committing secrets; use environment variables for datasource configuration.