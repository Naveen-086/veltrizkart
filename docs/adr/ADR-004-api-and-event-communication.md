# ADR-004: API and Event Communication

## Status

Accepted

## Date

2026-08-29

## Context

VeltrizKart requires communication between business domains.

Different workflows have different communication requirements.

## Decision

VeltrizKart will use:

### REST APIs

REST APIs will be used for:

- Request/response operations
- Customer-facing APIs
- Administrative APIs
- Seller APIs
- Synchronous business operations

### Asynchronous Messaging

Asynchronous messaging may be used for appropriate business events such as:

- Order lifecycle notifications
- Payment state notifications
- Shipment state notifications
- Notification processing
- Other workflows where asynchronous processing provides a clear benefit

## Principles

Communication must be:

- Explicit
- Documented
- Secure
- Observable
- Idempotent where required

Business-critical workflows must define failure and retry behavior.

## Consequences

### Positive

- Appropriate communication mechanism for each workflow.
- Reduced unnecessary synchronous coupling.
- Better support for asynchronous workloads.

### Negative

- Asynchronous workflows introduce eventual consistency.
- Message delivery failures require retry and recovery mechanisms.
- Observability is required across service boundaries.