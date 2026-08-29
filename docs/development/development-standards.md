# VeltrizKart Development Standards

## 1. Purpose

This document defines the engineering standards for developing VeltrizKart.

These standards apply to:

- Backend development
- Frontend development
- APIs
- Database access
- Infrastructure
- Testing
- Security
- Documentation
- CI/CD
- Observability

All contributors and AI coding tools must follow these standards.

---

# 2. General Engineering Principles

The project must prioritize:

1. Correctness
2. Security
3. Maintainability
4. Reliability
5. Observability
6. Performance
7. Testability
8. Clear documentation

Do not introduce complexity without a clear requirement.

---

# 3. Incremental Development

Development must be performed phase by phase.

For every phase:

1. Define the objective.
2. Identify prerequisites.
3. Implement only the required scope.
4. Run tests and validation.
5. Review the implementation.
6. Fix discovered problems.
7. Verify the completion criteria.
8. Stop before beginning the next phase.

No later phase should be implemented while the current phase remains incomplete.

---

# 4. Repository Rules

The repository must maintain a clear separation between:

- Application code
- Services
- Infrastructure
- Documentation
- Scripts
- CI/CD configuration

Documentation belongs under `docs/`.

Infrastructure configuration belongs under `infrastructure/`.

Reusable scripts belong under `scripts/`.

---

# 5. Git Standards

The default branch is:

`main`

Commits should be:

- Small
- Focused
- Descriptive
- Related to one logical change

Avoid large commits containing unrelated changes.

Recommended commit format:

`<type>: <short description>`

Examples:

`feat: add seller onboarding API`

`fix: prevent duplicate payment processing`

`docs: add seller verification ADR`

`test: add order service integration tests`

`refactor: simplify product validation`

---

# 6. Branching

Feature development should use dedicated branches.

Examples:

`feature/seller-onboarding`

`feature/product-verification`

`feature/customer-cart`

`fix/payment-idempotency`

`chore/development-tooling`

Do not perform large feature development directly on `main`.

---

# 7. Backend Standards

Backend services will use:

- Java
- Spring Boot
- Spring Security
- REST APIs
- PostgreSQL
- Flyway

Backend code should follow clear layers and responsibilities.

Typical structure:

Controller
    |
    v
Application / Service
    |
    v
Domain
    |
    v
Repository
    |
    v
Database

Controllers should remain thin.

Business logic must not be placed directly inside controllers.

---

# 8. API Standards

APIs must:

- Use explicit request DTOs.
- Use explicit response DTOs.
- Validate input.
- Return consistent error responses.
- Use appropriate HTTP status codes.
- Enforce authentication where required.
- Enforce authorization where required.
- Document request and response schemas.
- Support pagination where appropriate.
- Avoid exposing persistence entities directly.

API contracts should be documented before implementation where practical.

---

# 9. Error Handling

Errors must be predictable and machine-readable.

An API error should contain information such as:

- Error code
- Human-readable message
- Request/correlation ID where applicable
- Validation details where applicable

Example:

```json
{
  "code": "SELLER_NOT_APPROVED",
  "message": "Seller approval is required before product submission.",
  "requestId": "..."
}