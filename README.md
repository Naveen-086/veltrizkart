# VeltrizKart

> A verified local-shop marketplace connecting customers with trusted local sellers.

---

## Deployment and CI

The Docker-based local test stack and GitHub Actions checks are documented in
[docs/deployment/github-actions-ci.md](docs/deployment/github-actions-ci.md).
The AWS test deployment setup is documented in
[docs/deployment/aws-test-deployment.md](docs/deployment/aws-test-deployment.md).

## 1. Overview

VeltrizKart is a modern marketplace platform that connects customers with selected and verified local shops.

The platform enables customers to:

- Discover products
- View product information
- Compare products
- Add products to cart
- Add products to wishlist
- Checkout
- Make payments
- Track orders
- Review products
- Request returns where applicable
- Receive refunds where applicable

Local sellers can:

- Apply to join the marketplace
- Complete verification
- Manage their shop profile
- Submit products
- Provide original product images
- Maintain physical inventory
- Receive customer orders
- Prepare products
- Package products
- Coordinate applicable courier fulfillment
- View marketplace-related information

VeltrizKart provides the digital marketplace infrastructure.

---

# 2. Business Model

VeltrizKart follows a marketplace model.

VeltrizKart does not purchase or own seller inventory.

The seller remains responsible for:

- Physical inventory
- Product availability
- Product preparation
- Product packaging
- Applicable courier coordination

VeltrizKart provides:

- Marketplace discovery
- Seller verification
- Product verification
- Customer ordering
- Payment processing
- Marketplace commission
- Order coordination
- Shipment coordination
- Reviews
- Returns
- Refunds
- Notifications
- Administration

---

# 3. Marketplace Commission

The initial marketplace commission assumption is:

**10%**

Example:

```text
Product selling price = ₹2,000

VeltrizKart commission = ₹200

Seller amount before other applicable adjustments = ₹1,800