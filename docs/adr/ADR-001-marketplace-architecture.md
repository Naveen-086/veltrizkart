# ADR-001: Marketplace Architecture

## Status

Accepted

## Date

2026-08-29

## Context

VeltrizKart is a verified local-shop marketplace.

The platform connects customers with selected and verified local shops.

VeltrizKart does not own seller inventory.

The seller remains responsible for physical products, inventory, product preparation, packaging, and applicable courier coordination.

The platform is responsible for marketplace capabilities including seller verification, product verification, catalog presentation, customer ordering, payment processing, commissions, order coordination, shipment coordination, reviews, returns, refunds, notifications, and administration.

## Decision

VeltrizKart will be designed as a domain-oriented platform with independently deployable services and explicit business boundaries.

Each service should have a clearly defined responsibility and data ownership.

The architecture must be implemented incrementally rather than as an uncontrolled full-platform implementation.

## Rationale

This approach provides:

- Clear ownership
- Independent scaling
- Independent deployment
- Better maintainability
- Clear security boundaries
- Easier future evolution
- Better fault isolation

## Consequences

### Positive

- Business responsibilities are clearly separated.
- Services can evolve independently.
- Domain ownership is explicit.
- Future scaling is easier.

### Negative

- Distributed systems introduce operational complexity.
- Cross-service communication requires careful design.
- Observability becomes important.
- Data consistency across services requires explicit patterns.

## Alternatives Considered

### Single Monolithic Application

Rejected for the final target architecture because the platform is expected to contain multiple independently evolving business domains.

### Unstructured Microservices

Rejected because services must have explicit domain boundaries and ownership rather than being split arbitrarily.

## Notes

Implementation will proceed incrementally according to the project phase gates.