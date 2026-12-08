<!--
Sync Impact Report
- Version change: 2.0.0 -> 1.0.0 (metadata correction: initial concrete constitution treated as v1.0.0)
- List of modified principles (old title -> new title if renamed):
  - "I. API Contract First" -> replaced by "I. Layered Backend Architecture (Controller/Service/Repository)"
  - "II. Security by Default" -> replaced by "II. Service-Layer Business Logic"
  - "III. Reliability and Correctness" -> replaced by "III. DTOs Separate API and Persistence Models"
  - "IV. Test Coverage for Critical Paths" -> replaced by "IV. REST Conventions and HTTP Semantics"
  - "V. Observability and Maintainability" -> replaced by "V. Input Validation and Centralized Error Handling"
  - (new) "VI. Automated Testing with JUnit 5 and Mockito"
  - (new) "VII. Security and Sensitive Data Protection"
  - (new) "VIII. Database Schema Changes via Migrations"
  - (new) "IX. Readable, Maintainable, Low-Complexity Code"
  - (new) "X. Payment Design: Cash and Card (Design-Ready)"
- Added sections: "Technical Constraints & Stack (Backend Only)", expanded "Development Workflow & Delivery Discipline"
- Removed sections: none (sections reworked in place)
- Follow-up TODOs: none
-->
# Treats by DI Backend Constitution

## Core Principles

### I. Layered Backend Architecture (Controller/Service/Repository)
The backend MUST follow a clean, layered architecture with Controller, Service, and Repository
layers. Controllers MUST handle HTTP concerns (routing, request/response mapping) and MUST NOT
contain core business rules. Repositories MUST encapsulate persistence access patterns for the
data layer. Dependencies MUST flow inward toward business logic (Service) rather than leaking
persistence or transport details upward inappropriately.

### II. Service-Layer Business Logic
Business logic MUST live in the Service layer. Controllers MUST remain thin and delegate
decisions, validations that are business-rule-driven, and orchestration to Services. This keeps
behavior testable and consistent across entry points.

### III. DTOs Separate API and Persistence Models
The API MUST use DTOs to separate requests and responses from database entities. Controllers and
clients MUST exchange DTOs (or explicitly defined API models); JPA/entity types MUST NOT be
exposed directly as the external API contract unless a change is explicitly justified and
documented. Mapping between DTOs and entities MUST be explicit and maintainable.

### IV. REST Conventions and HTTP Semantics
The backend MUST follow REST API conventions and use appropriate HTTP methods and status codes.
Resource-oriented URLs, consistent error shapes, and idempotency considerations where relevant
MUST be applied. Contract changes MUST be reviewed and documented before implementation merges.

### V. Input Validation and Centralized Error Handling
Incoming data MUST be validated at the API boundary using clear, user-safe validation rules.
The backend MUST implement centralized exception handling (e.g., a global handler) so errors
return consistent HTTP responses and messages appropriate for clients. Validation and error
behavior MUST be documented when it affects API consumers.

### VI. Automated Testing with JUnit 5 and Mockito
Automated tests MUST be written using JUnit 5 and Mockito where mocking is appropriate. Critical
paths (including authentication/authorization, order or payment-related flows when present, and
data integrity rules) MUST be covered by tests proportional to risk. Tests MUST be reliable,
repeatable, and MUST NOT require uncontrolled external services unless isolated and documented.

### VII. Security and Sensitive Data Protection
Sensitive data MUST be protected and security best practices MUST be followed. Authentication and
authorization MUST be enforced on protected endpoints. Secrets MUST NOT be committed to source
control and MUST come from secure environment configuration. Logs and error responses MUST NOT
expose secrets, tokens, or unnecessary sensitive personal data.

### VIII. Database Schema Changes via Migrations
Database schema changes MUST be managed through database migrations (Flyway). Manual,
undocumented schema changes to shared environments are not permitted. Migration files MUST be
reviewed as part of changes that affect persistence.

### IX. Readable, Maintainable, Low-Complexity Code
Code MUST remain readable and maintainable. Unnecessary complexity MUST be avoided (YAGNI).
Naming, structure, and boundaries MUST be clear so a beginner-friendly explanation of decisions
is possible during review and handoff.

### X. Payment Design: Cash and Card (Design-Ready)
Payment functionality MUST be designed to support cash and card payments. Implementations MUST
keep payment concerns extensible and explicit about supported methods (cash, card) without
inventing unapproved providers or flows. Any payment integration choices beyond this design
intent MUST be explained and approved before introduction.

## Technical Constraints & Stack (Backend Only)

This constitution governs backend development only. The frontend is a separate project
(React + TypeScript, separate repository) and MUST NOT be treated as part of this backend repo.

- Language/runtime: Java 25.
- Framework: Spring Boot.
- Database: MySQL (relational).
- Build and dependency management: Maven.
- Schema migrations: Flyway (required for all schema changes).
- API style: REST; clients (including the separate frontend) communicate over HTTP REST.
- Data transfer: DTOs for API requests/responses; entities remain internal to persistence unless
  explicitly justified.
- The backend MUST NOT introduce additional technologies or dependencies without explaining why
  they are needed (see Development Workflow). This includes drivers, frameworks, messaging
  systems, caches, or payment SDKs beyond agreed scope.
- Product data integrity rule: MUST NOT invent product information, prices, ingredients,
  allergens, or delivery conditions. Such values MUST come from approved sources of truth
  (e.g., requirements, fixtures explicitly approved, or configured data) and be called out if
  missing.

## Development Workflow & Delivery Discipline

- Work incrementally, one feature at a time. Do not generate the entire application at once.
- Before implementing a feature, create its specification, implementation plan, and tasks
  (per the project’s Spec Kit workflow) and obtain agreement on scope for that stage.
- Implement only the tasks agreed for the current stage. Do not modify unrelated parts of the
  application.
- Explain important technical decisions in beginner-friendly language.
- Do not introduce additional technologies or dependencies without explaining why they are
  needed.
- Ask for clarification when an important requirement is unclear.
- Do not invent product information, prices, ingredients, allergens, or delivery conditions.
- Reviews MUST verify compliance with this constitution, including layer boundaries, DTO usage,
  migration usage, testing expectations, and security practices.

## Governance

This constitution supersedes local practices when they conflict for this backend repository.
Amendments MUST be documented in this file with a version bump and an updated `Last Amended`
date. Any amendment MUST include a clear rationale and, for breaking governance changes, a
migration or communication plan.

Versioning policy:
- MAJOR: Backward-incompatible governance or principle removals/redefinitions.
- MINOR: New principle/section added or materially expanded guidance.
- PATCH: Clarifications, wording, typo fixes, non-semantic refinements.

Compliance review expectations:
- Reviewers MUST verify changes against the current constitution during review.
- Complexity or policy exceptions MUST be justified in writing and tied to a follow-up plan when
  appropriate.

**Version**: 1.0.0 | **Ratified**: 2026-12-08 | **Last Amended**: 2026-12-08