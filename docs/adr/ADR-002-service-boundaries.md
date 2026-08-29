# ADR-002: Service Boundaries

## Status

Accepted

## Date

2026-08-29

## Context

VeltrizKart contains multiple business capabilities including identity, customer, seller, catalog, cart, order, payment, shipment, review, notification, and administration.

Without explicit boundaries, business logic can become tightly coupled.

## Decision

The platform will use business-domain-oriented service boundaries.

Initial target domains include:

- Identity
- Customer
- Seller
- Catalog
- Cart
- Order
- Payment
- Shipment
- Review
- Notification
- Administration

Additional domains such as commission, return, refund, search, and analytics may be separated where their operational and ownership requirements justify it.

## Rationale

Service boundaries should follow business ownership rather than technical layers.

Each service should have:

- Clear responsibilities
- Clear APIs
- Clear data ownership
- Clear authorization requirements
- Clear operational ownership

## Consequences

### Positive

- Clear separation of responsibilities.
- Easier independent development.
- Better ownership of business data.
- Reduced accidental coupling.

### Negative

- More deployment units.
- More network communication.
- More operational complexity.

## Constraint

Services must not be created merely to increase the number of services.

A domain boundary must have a valid business or technical reason.