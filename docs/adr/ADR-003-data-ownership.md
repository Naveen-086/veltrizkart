# ADR-003: Data Ownership

## Status

Accepted

## Date

2026-08-29

## Context

Multiple VeltrizKart domains require persistent data.

Shared ownership of the same business data can create coupling and inconsistent state.

## Decision

Each major business domain will have a clearly defined source of truth.

Examples:

| Domain | Primary Responsibility |
|---|---|
| Identity | Authentication and identity |
| Customer | Customer profile and addresses |
| Seller | Seller and shop information |
| Catalog | Product and catalog information |
| Cart | Customer cart |
| Order | Order lifecycle |
| Payment | Payment transaction state |
| Shipment | Shipment and tracking state |
| Review | Product reviews and ratings |

Financial information must remain auditable.

Cache systems must not become the authoritative source for critical business records.

## Rationale

Explicit data ownership improves:

- Consistency
- Security
- Maintainability
- Auditing
- Service independence

## Consequences

Services must communicate through defined APIs or approved asynchronous mechanisms instead of directly manipulating another service's business data.

Cross-domain workflows must explicitly define consistency requirements.