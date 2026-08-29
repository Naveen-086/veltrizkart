# VeltrizKart System Architecture

## 1. Purpose

VeltrizKart is a verified local-shop marketplace platform.

The platform connects customers with selected and verified local shops. VeltrizKart does not own the products listed by sellers and does not operate its own product inventory or warehouse as part of the marketplace model.

The primary business objective is:

> Better quality at the best price.

The platform provides the digital marketplace, seller onboarding and verification, product verification, customer experience, payment collection, commission management, order coordination, shipment coordination, reviews, returns, refunds, notifications, and administrative capabilities.

---

## 2. Business Model

VeltrizKart operates as a marketplace between:

- Customers
- Verified local shops
- VeltrizKart
- Courier/logistics providers

The shop owns the physical product and inventory.

VeltrizKart provides the platform through which customers discover products and place orders.

### High-Level Business Flow

Customer
    |
    v
VeltrizKart Marketplace
    |
    v
Verified Shop
    |
    v
Product
    |
    v
Customer Order
    |
    v
Payment
    |
    +--> VeltrizKart Commission
    |
    +--> Seller Settlement
    |
    v
Shop Packaging
    |
    v
Courier
    |
    v
Customer Delivery

---

## 3. Core Principles

The system should follow these principles:

1. Seller-first marketplace architecture.
2. Customer experience should be simple and reliable.
3. Seller and product verification are first-class capabilities.
4. Product authenticity and quality should be supported through verification workflows.
5. VeltrizKart should not become the authoritative owner of seller inventory.
6. Financial transactions must be auditable.
7. Payment processing must be idempotent.
8. Security must be applied by default.
9. APIs must have explicit contracts.
10. Business-critical data must have clear ownership.
11. Original product images must be preserved where image processing is used.
12. The platform should be extensible for future courier and recommendation integrations.
13. The system should support incremental implementation and independent verification of each phase.

---

## 4. Main Actors

### Customer

A customer can:

- Register
- Authenticate
- Manage profile
- Manage addresses
- Browse products
- Search products
- View product details
- Add products to cart
- Manage wishlist
- Checkout
- Make payments
- Track orders
- Review products
- Request returns
- Receive refunds where applicable

### Seller / Local Shop

A seller can:

- Apply to become a VeltrizKart seller
- Submit business information
- Complete verification
- Access an approved seller account
- Submit products
- Upload product information
- Upload original product images
- Manage approved products
- Receive orders
- Prepare packages
- Coordinate courier fulfillment
- View order and settlement information

### VeltrizKart Administrator

An administrator can:

- Review seller applications
- Approve or reject sellers
- Review submitted products
- Approve or reject products
- Manage catalog information
- Monitor orders
- Monitor payments
- Manage commissions
- Handle disputes
- Manage returns/refunds
- Moderate reviews
- Monitor platform activity

### Courier / Logistics Provider

A courier provider can be integrated to support:

- Shipment creation
- Pickup coordination
- Shipment tracking
- Delivery status
- Delivery confirmation
- Open-box delivery workflows where supported

---

## 5. Seller Verification

Seller onboarding is a controlled process.

### Seller Lifecycle

SHOP DISCOVERED
    |
    v
SHOP AGREES TO JOIN
    |
    v
SELLER APPLICATION
    |
    v
BUSINESS VERIFICATION
    |
    +---- REJECTED
    |
    v
APPROVED
    |
    v
SELLER ACCOUNT CREATED
    |
    v
SELLER LOGIN

Only approved sellers should be allowed to publish products.

---

## 6. Product Verification

Products submitted by sellers must pass the applicable VeltrizKart review process before publication.

### Product Lifecycle

DRAFT
  |
  v
SUBMITTED
  |
  v
UNDER REVIEW
  |
  +---- REJECTED
  |
  v
APPROVED
  |
  v
PUBLISHED
  |
  v
UNPUBLISHED / ARCHIVED

The verification workflow should support auditability.

---

## 7. Product Image Processing

Seller-provided original product images must be preserved.

Where image enhancement or processing is performed, the system should maintain separate references for:

- Original image
- Processed image
- Thumbnail image

The original image must not be silently overwritten by the processed image.

---

## 8. Pricing and Commission

The seller determines the product selling price.

VeltrizKart applies a marketplace commission.

Initial business rule:

> VeltrizKart commission = 10% of the applicable product selling amount.

Example:

Product selling price = ₹2,000

VeltrizKart commission = ₹200

Seller amount before other applicable adjustments = ₹1,800

The exact treatment of shipping, packaging, taxes, refunds, discounts, and other adjustments must be defined before implementing the final settlement logic.

---

## 9. Inventory Ownership

The marketplace does not own seller inventory.

Physical inventory remains under the seller's control.

The platform may maintain product availability information supplied by sellers, but the business model must not assume that VeltrizKart owns or stores seller inventory.

Future inventory synchronization mechanisms may be introduced where required.

---

## 10. Order Flow

### Customer Order

CUSTOMER
    |
    v
PRODUCT SELECTION
    |
    v
CART
    |
    v
CHECKOUT
    |
    v
PAYMENT
    |
    v
ORDER CREATED
    |
    v
SELLER NOTIFIED
    |
    v
SELLER PREPARES PRODUCT
    |
    v
PACKAGING
    |
    v
COURIER
    |
    v
DELIVERY
    |
    v
CUSTOMER

Order state transitions must be explicit and auditable.

---

## 11. Courier Model

The seller is responsible for preparing the product for shipment and coordinating applicable courier activities according to the business process.

The platform should support future integration with courier providers.

Potential future capabilities include:

- Courier provider selection
- Courier office selection
- Pickup coordination
- Shipment tracking
- Delivery status
- Nearest courier office discovery
- Open-box delivery support

These capabilities should be implemented incrementally.

---

## 12. Open-Box Delivery

Where supported by the delivery process, orders may use an open-box delivery workflow.

Conceptual flow:

PACKAGE ARRIVES
    |
    v
CUSTOMER VERIFICATION
    |
    +---- ACCEPT
    |
    +---- REPORT ISSUE

The final operational and refund rules for open-box delivery must be explicitly defined before implementation.

---

## 13. Major System Domains

The platform will contain the following major business domains:

- Identity
- Customer
- Seller
- Seller Verification
- Catalog
- Product Verification
- Cart
- Wishlist
- Pricing
- Checkout
- Order
- Payment
- Commission
- Shipment
- Delivery
- Return
- Refund
- Review
- Notification
- Administration
- Search
- Analytics

---

## 14. Architectural Style

The final production architecture is expected to use independently deployable services with clear domain boundaries.

Services must own their business responsibilities and data.

The platform should avoid unnecessary coupling between domains.

Communication mechanisms should be selected based on the business requirement:

- Synchronous REST APIs for request/response operations
- Asynchronous messaging for appropriate business events

---

## 15. Data Ownership

Each business domain should have a clearly defined source of truth.

Examples:

Identity
    -> Authentication and identity data

Customer
    -> Customer profile and address data

Seller
    -> Seller/shop data

Catalog
    -> Product and catalog data

Order
    -> Order lifecycle

Payment
    -> Payment transaction state

Shipment
    -> Shipment and tracking state

Review
    -> Reviews and ratings

Financial records must be auditable and must not rely solely on cache data.

---

## 16. Security Principles

The platform must implement:

- Authentication
- Authorization
- Role-based access control
- Secure password handling
- Token/session security
- Input validation
- Rate limiting
- Secure secrets management
- Audit logging
- Secure file upload handling
- API protection
- Protection against common web vulnerabilities

Security-sensitive operations must require appropriate authorization.

---

## 17. API Principles

REST APIs must:

- Use explicit request DTOs
- Use explicit response DTOs
- Validate input
- Avoid exposing persistence entities directly
- Return stable machine-readable error codes
- Support authentication and authorization requirements
- Document pagination where applicable
- Document filtering and sorting where applicable
- Have OpenAPI documentation

---

## 18. Observability

The system should provide:

- Structured logs
- Correlation/request IDs
- Application metrics
- Health checks
- Distributed tracing where appropriate
- Audit logs for sensitive business operations

Sensitive data must not be unnecessarily written into logs.

---

## 19. Scalability Principles

The platform should support:

- Horizontal scaling
- Stateless application services where practical
- Database indexing
- Caching where appropriate
- Asynchronous processing where appropriate
- Efficient image delivery
- CDN integration
- Search infrastructure
- Controlled external integrations

Scaling decisions should be driven by actual workload and business requirements.

---

## 20. Architectural Constraints

The platform must not introduce infrastructure solely for technology preference.

Every major infrastructure component must have a documented purpose.

The system should prioritize:

- Correctness
- Security
- Maintainability
- Observability
- Reliability
- Cost awareness
- Clear ownership
- Incremental delivery

---

## 21. Architecture Evolution

The architecture will be implemented incrementally.

Each implementation phase must:

1. Define the objective.
2. Define prerequisites.
3. Implement only the required scope.
4. Verify the implementation.
5. Pass the phase completion gate.
6. Stop before the next phase begins.

No later phase should be started until the current phase has been explicitly verified as complete.

---

## 22. Current Architecture Status

Status:

FOUNDATION DOCUMENTATION

This document establishes the initial architecture baseline.

Implementation details will be added incrementally during subsequent phases.

Changes to significant architectural decisions must be recorded as Architecture Decision Records (ADRs).