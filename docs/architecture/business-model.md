# VeltrizKart Marketplace Business Model

## 1. Business Vision

VeltrizKart is a verified local-shop marketplace.

The platform connects customers with selected and verified local shops and enables customers to discover, purchase, and receive products from those shops.

Core motto:

> Better quality at the best price.

---

## 2. Marketplace Model

VeltrizKart does not purchase or own seller products.

VeltrizKart does not operate seller inventory as its own inventory.

The local shop remains responsible for:

- Physical product ownership
- Physical inventory
- Product availability
- Product preparation
- Product packaging
- Applicable courier coordination
- Applicable packaging and courier costs

VeltrizKart provides the marketplace and digital platform.

---

## 3. Main Participants

### Customer

The customer uses VeltrizKart to:

- Discover products
- View product information
- Compare available products
- Add products to cart
- Add products to wishlist
- Checkout
- Pay
- Track orders
- Receive products
- Review products
- Request returns where applicable
- Receive refunds where applicable

### Local Shop / Seller

The seller:

- Is selected or invited by VeltrizKart
- Applies/onboards onto the platform
- Provides business information
- Completes verification
- Receives a seller account after approval
- Submits products
- Provides product information
- Provides original product images
- Maintains physical inventory
- Receives customer orders
- Prepares products
- Packages products
- Coordinates applicable courier fulfillment

### VeltrizKart

VeltrizKart:

- Selects local shops
- Verifies sellers
- Creates/activates approved seller accounts
- Reviews submitted products
- Verifies products
- Publishes approved products
- Provides customer marketplace functionality
- Collects customer payments
- Calculates marketplace commission
- Coordinates order information
- Coordinates applicable shipment information
- Handles platform administration
- Supports reviews, returns, refunds, and disputes
- Provides notifications and analytics

### Courier / Logistics Provider

Courier providers may support:

- Pickup
- Shipment
- Tracking
- Delivery
- Delivery confirmation
- Open-box delivery where supported

---

## 4. Seller Onboarding

Seller onboarding is controlled.

### Seller Flow

SHOP IDENTIFIED
    |
    v
SHOP APPROACHED
    |
    v
SHOP AGREES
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
SELLER CREDENTIALS PROVIDED
    |
    v
SELLER LOGIN

Only approved sellers can submit products for publication.

---

## 5. Seller Verification

Seller verification may include:

- Shop identity
- Business information
- Contact information
- Shop location
- Required business documents
- Applicable verification information

The exact verification documents and legal requirements must be finalized before production implementation.

Seller verification status should be auditable.

---

## 6. Product Submission

An approved seller can submit products.

A product submission may contain:

- Product name
- Description
- Category
- Brand
- Selling price
- Available quantity
- Product attributes
- Product specifications
- Original product images
- Applicable seller information

Product submissions must enter a review workflow before publication.

---

## 7. Product Verification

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

VeltrizKart may review:

- Product information
- Product category
- Product images
- Product authenticity
- Product condition
- Product quality requirements
- Pricing information
- Seller-provided details

The exact operational verification checklist must be finalized before production rollout.

---

## 8. Product Images

Sellers provide original product images.

The platform may process images for marketplace presentation.

Original images must be preserved.

Where processing is performed, the platform should maintain separate references for:

- Original image
- Processed image
- Thumbnail image

Processing must not destroy the original seller-provided image.

---

## 9. Product Pricing

The seller determines the product selling price.

VeltrizKart does not purchase inventory and does not set a wholesale inventory price.

Example:

Product selling price:

₹2,000

---

## 10. VeltrizKart Commission

Initial marketplace commission:

10%

Example:

Product selling price = ₹2,000

VeltrizKart commission = ₹200

Seller amount before other applicable adjustments = ₹1,800

The exact financial treatment of:

- Taxes
- Discounts
- Coupons
- Shipping charges
- Packaging charges
- Refunds
- Returns
- Payment gateway fees
- Other adjustments

must be formally defined before final settlement implementation.

---

## 11. Commission Principle

The initial business assumption is:

> VeltrizKart earns 10% marketplace commission on the applicable product selling amount.

Commission calculation must be deterministic and auditable.

Every commission calculation should be traceable to the associated order and order items.

---

## 12. Inventory Ownership

Physical inventory belongs to the seller.

VeltrizKart does not own or warehouse seller products under this marketplace model.

The platform may maintain seller-provided availability information.

Inventory synchronization may be introduced in a later phase if required.

---

## 13. Order Flow

CUSTOMER
    |
    v
PRODUCT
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
SELLER PACKAGES PRODUCT
    |
    v
COURIER
    |
    v
CUSTOMER

Order state changes must be auditable.

---

## 14. Seller Fulfillment

The seller is responsible for:

- Accepting/preparing the order
- Preparing the product
- Packaging the product
- Making the product available for courier collection
- Coordinating applicable courier activities

VeltrizKart coordinates the marketplace order information and applicable shipment information.

---

## 15. Courier Model

The platform should be designed to support courier integrations.

Potential capabilities:

- Courier provider selection
- Pickup coordination
- Courier office selection
- Shipment creation
- Tracking
- Delivery status
- Delivery confirmation
- Nearest courier office discovery

These capabilities should be implemented incrementally.

---

## 16. Open-Box Delivery

Where supported, an order may use open-box delivery.

Conceptual flow:

PACKAGE ARRIVES
    |
    v
CUSTOMER OPENS PACKAGE
    |
    v
CUSTOMER VERIFIES PRODUCT
    |
    +---- ACCEPT
    |
    +---- REPORT ISSUE

The exact operational rules for:

- Product mismatch
- Damaged product
- Missing product
- Rejection at delivery
- Return initiation
- Refund handling

must be finalized before production implementation.

---

## 17. Returns

Returns may be supported according to:

- Product eligibility
- Seller policy
- VeltrizKart policy
- Applicable legal requirements
- Delivery condition
- Open-box outcome

Return rules must be explicit and auditable.

---

## 18. Refunds

Refunds must be linked to:

- Original order
- Order item
- Payment transaction
- Return where applicable
- Refund reason
- Refund status

Refund processing must be idempotent.

---

## 19. Customer Trust

The platform should improve customer trust through:

- Verified sellers
- Verified products
- Accurate product information
- Original product image preservation
- Transparent pricing
- Seller information
- Reviews and ratings
- Order tracking
- Appropriate return/refund handling
- Open-box delivery where supported

---

## 20. Seller Trust

Seller trust should be supported through:

- Controlled onboarding
- Seller verification
- Clear seller identity
- Product review
- Order visibility
- Settlement visibility
- Defined marketplace policies

---

## 21. Business Rules Requiring Finalization

The following rules require explicit business decisions before final implementation:

1. Exact seller verification documents.
2. Exact product verification checklist.
3. Commission calculation base.
4. Tax treatment.
5. Payment gateway fee responsibility.
6. Shipping charge responsibility.
7. Packaging charge responsibility.
8. Discount responsibility.
9. Coupon responsibility.
10. Seller settlement timing.
11. Seller cancellation rules.
12. Customer cancellation rules.
13. Return eligibility.
14. Refund rules.
15. Open-box rejection rules.
16. Damaged-product responsibility.
17. Product authenticity dispute process.
18. Courier responsibility.
19. Delivery failure process.
20. Seller suspension rules.

These decisions must not be silently assumed during implementation.

---

## 22. Business Model Status

Current status:

FOUNDATION DEFINED

The marketplace model is documented.

Undecided business policies will be finalized before implementing the affected financial, fulfillment, return, refund, and verification workflows.