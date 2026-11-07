# VeltrizKart Production-Readiness Audit

## Current working-tree verification

**Release status: NOT READY for real customers or production payments.**

This update supplements the historical audit below. Hardening changes are
local and have not been deployed. The current V1 direction is the existing AWS
EC2 deployment path with S3 product-image storage; it remains a test topology,
not a completed production deployment.

### Changes and checks completed

- Added a fail-closed production Spring profile, secure initial-admin bootstrap,
  safer JWT diagnostics, bounded database pooling, health probes, and graceful
  shutdown.
- Upgraded the frontend toolchain and production container to Node 24; fixed
  the `/products` prerender failure by adding the required Suspense boundary.
- Added tests for production administrator bootstrap and JWT expiration
  validation.
- `mvn -B test` with a test-only JWT secret: 112 tests passed; the first local
  run without that test configuration failed at application-context startup.
- After seller-only uploads, private S3 access, and approval-gating changes,
  the full backend suite passed again: 113 tests, zero failures.
- Frontend `npm run typecheck` passed after dependencies were restored from the
  existing app lockfile. The backend Docker image build and AWS Compose
  interpolation also passed.
- A prior production-profile Spring context startup passed with dummy test
  configuration. Startup against the newly required S3/Cashfree production
  settings remains unverified.
- Frontend production build, type-check, and both Docker image builds passed.
  Production-container smoke checks returned HTTP 200 for `/products` and
  `/actuator/health`.
- ESLint completed with 0 errors and 212 warnings. The build warns that React
  18 support is deprecated in Next.js 16; plan a React 19 upgrade before moving
  to Next.js 17.
- `npm audit --omit=dev --audit-level=high` found no production dependency
  vulnerabilities. The full dependency tree still has 8 moderate findings in
  development tooling; no high/critical findings were reported.
- AWS Compose interpolation and `git diff --check` passed.

### Remaining launch blockers

- Authenticated customer, seller, admin, and courier workflows are not fully
  tested. Cashfree sandbox checkout/refund/payout and real email delivery were
  not exercised.
- No AWS deployment was performed. The EC2 Compose setup remains explicitly
  test-only: PostgreSQL/Redis run on the instance, and backups, restore,
  rollback, monitoring, capacity, and production credentials remain
  unverified.
- Product-image uploads now use S3 in the production Spring profile and local
  disk in development. The public local static-file handler is disabled when
  S3 storage is selected. Existing relative image URLs have not been migrated;
  migrate their files and database URLs into S3 before enabling the production
  profile, or those legacy images will not be served.
- Cashfree payment and payout environment-to-host checks have unit coverage;
  no authenticated Cashfree sandbox transaction or live credentials were
  exercised.
- The backend production Docker image builds, and the AWS Compose file
  validates with deployment values supplied.
- Review the working tree before committing. Local untracked credential-helper
  and scratch files remain excluded from deployment; do not stage them or any
  `.env` file.

## Historical audit snapshot

The following sections preserve the earlier audit findings and are superseded
where they conflict with the current verification update above.

## Executive summary

**Release status: NOT READY for Version 1 production deployment.**

Read-only architecture inspection, local smoke checks, representative API checks,
database metadata checks, and low-volume local latency samples were completed.
The backend regression suite passed. Two confirmed security findings were fixed
and retested. However, complete authenticated customer/seller/admin/courier
workflows, actual email delivery, authenticated Cashfree sandbox transactions,
load testing, and several deployment checks remain untested or blocked.

No live payment, payout, refund, deployment, destructive database operation, or
email send was performed. No `.env` values were inspected. No synthetic database
records were created.

## Scope and limitations

- The application is a Next.js 16.4.5 frontend (React 18.3.1) and Spring Boot 4
  modular monolith.
- The implemented payment gateway is Cashfree, not Razorpay as named in parts of
  the audit request.
- The repository was already dirty at the start of the audit: `.env.example` was
  modified and `apps/`, `services/`, and some documentation were untracked.
  Existing changes were preserved; no commit was made.
- The backend process already running during the audit was not restarted after
  the JWT security changes.
- Production environment values, backups, rollback, hosted infrastructure, and
  service-provider credentials were not inspected or validated.

## 1. Application architecture inspection report

### Dependency map

```text
Browser
  └─ Next.js 13 App Router
       └─ NEXT_PUBLIC_API_BASE_URL (default: http://localhost:8081)
            └─ Spring Boot REST API (JWT bearer authentication)
                 ├─ PostgreSQL 17 + Flyway migrations
                 ├─ Redis
                 ├─ Cashfree Payment Gateway, refunds, and seller payouts
                 ├─ Geoapify address geocoding
                 ├─ SMTP/Brevo outbound email
                 └─ Local filesystem product-image storage

Deployment configurations observed:
  ├─ Local Docker Compose: frontend, backend, PostgreSQL, and Redis
  ├─ AWS pilot Compose: frontend, backend, PostgreSQL, Redis, and Caddy
  └─ Netlify configuration exists but has not been validated as a release path
```

The backend is organized as a modular monolith covering auth/security, users,
customers/addresses, catalog/products/images/reviews, orders/cart/payments,
seller settlements, courier dispatch, and notifications. Redis is configured
and present in Compose; active Redis use was not found in the Java source
searched. Cloudinary was listed in `.env.example` but was not found in the
active image-storage path; images are stored locally.

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| ARCH-01 | Architecture | Identify services and dependencies | Runtime dependencies and deployment topology are known | Frontend, backend, PostgreSQL, Redis, Cashfree, Geoapify, SMTP, local image storage, and Netlify/Compose configuration identified | PASS | None | N/A | Keep deployment and environment documentation aligned with the actual integrations | Inspection completed |
| ARCH-02 | Payments/docs | Compare documented provider with implementation | Docs and implementation identify the same provider | Application uses Cashfree; request text also mentions Razorpay | BLOCKED | Medium | Requirements/documentation mismatch | Confirm Cashfree as the intended provider and update any remaining Razorpay references | Not retested outside inspected files |

## 2. Smoke testing report

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| SMK-01 | Frontend | Open `/`, `/login`, `/seller/orders`, `/courier/dashboard` | Pages serve successfully | All returned HTTP 200 | PASS | None | N/A | None | Passed during audit |
| SMK-02 | Backend | Read Actuator health | API and dependencies available | HTTP 200; health `UP`; database and Redis `UP` | PASS | None | N/A | Restrict detailed health information appropriately for production | Passed during audit |
| SMK-03 | Infrastructure | Inspect Compose services | Required local dependencies are healthy | PostgreSQL and Redis containers were running and healthy | PASS | None | N/A | Add/confirm production application deployment separately | Passed during audit |
| SMK-04 | Database | Read Flyway status | Latest migration applied successfully | V40 marked successful | PASS | None | N/A | Continue applying migrations through the release pipeline | Passed during audit |
| SMK-05 | Cashfree | Check sandbox host reachability | Provider host is reachable without a transaction | HTTPS responded; the base URL returned 404; no authenticated API call was made | PASS | None | N/A | Perform authenticated sandbox integration testing in a separately approved run | No transaction performed |
| SMK-06 | Brevo SMTP | Check SMTP port reachability | SMTP host accepts a TCP connection | Port 587 accepted a TCP connection; no login or email was attempted | PASS | None | N/A | Validate SMTP credentials and deliverability without real-user addresses | No email sent |
| SMK-07 | Cloudinary | Check requested image integration | Cloudinary is wired and testable | Cloudinary integration was not found; current storage is local filesystem | NOT TESTED | Low | Integration is not implemented in the inspected application | Confirm whether Cloudinary is still a requirement | No test possible |

## 3. Functional testing report

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| FUN-01 | Auth UI | Submit empty login form | Required fields prevent submission | Email and password inputs are required; form validity was false | PASS | None | N/A | None | Passed in browser |
| FUN-02 | Auth UI | Submit empty registration form | Required fields prevent submission | Name, email, and password inputs are required; no account was created | PASS | None | N/A | None | Passed in browser |
| FUN-03 | Auth API | Submit invalid credentials | Request is rejected | Synthetic invalid login returned HTTP 401 | PASS | None | N/A | None | Passed against local API |
| FUN-04 | Auth/activation | Register, activate, and sign in successfully | Activation flow completes end to end | Not exercised because it can send an outbound email and requires an account | BLOCKED | Medium | Safe test account/email configuration unavailable | Use a dedicated test mailbox and explicitly approved test account | Not retested |
| FUN-05 | Customer/seller/admin/courier | Execute authenticated role workflows | Each role can complete its full workflow | No authenticated role accounts were used | BLOCKED | High | Role credentials and safe test fixtures were not available | Run end-to-end workflows with dedicated synthetic test identities | Not retested |
| FUN-06 | Catalog | Browse products and categories | Public catalog is available | Products and categories APIs returned HTTP 200; 10 products and 9 categories were returned | PASS | None | N/A | None | Passed |
| FUN-07 | Frontend tests | Run frontend unit/component tests | Frontend behaviors have automated regression coverage | No frontend test files were found in the inspected app/lib/components paths | NOT TESTED | Medium | No frontend test suite was found in the inspected paths | Add focused UI/component tests for auth, checkout, and role workflows | Not retested |

## 4. End-to-end testing report

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| E2E-01 | Storefront | Open a catalog product from the home page | Product details render | Product detail page rendered with product and review headings | PASS | None | N/A | None | Passed in browser |
| E2E-02 | Checkout | Customer login → cart → order → payment | Order and payment statuses remain consistent | No authenticated customer checkout was performed | BLOCKED | High | Requires safe test account/order and Cashfree sandbox execution | Run with a dedicated test customer and sandbox order | Not retested |
| E2E-03 | Fulfillment | Seller ready → admin settlement → seller-paid courier pickup | Courier sees full assignment and can confirm pickup only after payout | Workflow not executed end to end | BLOCKED | High | Requires authenticated test roles and payout fixture | Test using dedicated role accounts and non-live payout configuration | Not retested |
| E2E-04 | Browser runtime | Check tested pages for hydration/chunk failures | Pages render without runtime errors | No hydration or chunk-load errors occurred on tested pages; an intermittent CSS preload warning was observed | PASS | Low | Next.js-generated style preload was present; warning was not reproducible on the latest reload | Monitor on a clean production build; do not suppress without a reproducible root cause | Latest reload rendered successfully |

## 5. Payment gateway testing report

The application integrates with Cashfree. No Cashfree credentials were used for
external calls, and no sandbox order, transaction, payout, or refund was
initiated.

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| PAY-01 | Cashfree connectivity | Reach sandbox host | Sandbox host is reachable | HTTPS connection succeeded; unauthenticated base path returned 404 | PASS | None | N/A | Use sandbox API credentials only in an explicitly approved transaction test | No API credentials sent |
| PAY-02 | Payment service | Reject missing credentials and provider-order mismatch | Invalid setup or mismatched order is rejected without persisting payment | Both cases covered by unit tests | PASS | None | N/A | Add tests for successful/failed provider responses and amount/currency mismatch | Included in 73-test backend suite |
| PAY-03 | Payment verification | Verify `PAID`, amount, currency, and payment record | Only confirmed matching Cashfree payment changes order/payment state | Checks are present in source; no provider response was exercised | NOT TESTED | High | No authenticated sandbox transaction was run | Add mocked response tests and perform a dedicated sandbox verification run | Not retested against Cashfree |
| PAY-04 | Refund | Create and reconcile Cashfree refund | Refund status changes only after provider confirmation | Refund state-machine tests passed; Cashfree HTTP create/reconcile path was not exercised | NOT TESTED | High | No authenticated provider call or direct HTTP-service test | Add direct mocked HTTP tests; execute approved sandbox refund cases | State unit tests passed; provider path not retested |
| PAY-05 | Seller payout | Create/reconcile Cashfree settlement | Only eligible seller payout is recorded and reconciled | Settlement and payout unit tests passed; no transfer was sent | PASS | None | N/A | Exercise provider sandbox transfer/reconciliation before launch | Unit tests passed; provider transfer not retested |
| PAY-06 | Webhooks | Verify signatures and duplicate delivery | If webhooks are used, signatures and idempotency are enforced | No payment webhook endpoint was found; app verifies payment by querying Cashfree | NOT TESTED | Medium | Webhook flow is not implemented in inspected code | Confirm polling verification is sufficient for the business/provider contract or implement webhook handling | Not retested |

Targeted payment/refund/settlement-related tests passed: 14 tests, zero failures
or errors. These are isolated tests, not live gateway tests.

## 6. Security vulnerability report

The read-only security review identified two confirmed issues. Both were fixed
and regression-tested.

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| SEC-01 | JWT configuration | Start without a configured signing secret | Startup must not use a known key | Removed the fixed fallback; `JwtService` now fails startup if `JWT_SECRET` is absent or shorter than 64 bytes | PASS | HIGH | A known development fallback was previously used | Set a unique random 64-byte-or-longer secret through deployment secrets | Missing/short/valid key cases covered by tests |
| SEC-02 | JWT authorization | Use a token for a disabled account | Disabled user must not be authenticated | JWT filter now checks `UserDetails.isEnabled()` before installing authentication | PASS | MEDIUM | Filter previously checked token validity but not account enabled state | Keep the account-state check; use revocation if immediate disablement is required | Disabled and enabled account tests pass |
| SEC-03 | Other OWASP categories | Static source review | Identify confirmed exploitable issues | No additional confirmed findings were reported by the read-only review; dynamic security testing was not performed | NOT TESTED | N/A | No exploit tests or external scans were authorized/performed | Run approved dependency/static/dynamic scans before release | Not retested dynamically |

`JWT_SECRET` must be supplied at runtime and must contain at least 64 bytes.
Generate a unique value locally (for example, `openssl rand -hex 32`); do not
commit or share it. The audit did not inspect `.env` values.

## 7. API testing report

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| API-01 | Public catalog | GET products/categories | Public read endpoints return valid responses | Both returned HTTP 200 | PASS | None | N/A | None | Passed |
| API-02 | Authorization | Read representative customer, seller, admin, and courier routes without a token | Protected APIs return 401 | All representative routes returned HTTP 401 | PASS | None | N/A | Continue role-specific tests with dedicated accounts | Passed |
| API-03 | Validation | Submit empty login and registration payloads | Invalid inputs return client errors without creating records | Both returned HTTP 400; no records were created | PASS | None | N/A | Add boundary/type validation tests across all request DTOs | Passed |
| API-04 | CORS | Preflight from configured local frontend origin | Allowed origin/methods are returned | HTTP 200; local origin and configured methods returned | PASS | None | N/A | Validate exact production origins before deployment | Passed |
| API-05 | Payment API docs | Compare verification method/path | Docs match controller and frontend | Corrected docs from POST to GET and documented `cashfree_order_id` query parameter | PASS | LOW | Documentation described the wrong HTTP method | Keep API docs generated or tested against controller mappings | Text match verified |
| API-06 | Endpoint coverage | Test every endpoint/method/role and response schema | All routes are covered | Only representative routes were exercised; no authenticated role matrix or exhaustive endpoint suite ran | NOT TESTED | Medium | No dedicated test identities/API collection used | Add comprehensive automated API tests for all documented routes | Not retested |

## 8. Database integrity report

All database queries were read-only.

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| DB-01 | Flyway | Check latest migration | Latest migration succeeded | V40 marked successful | PASS | None | N/A | Continue migration validation in release deployment | Passed |
| DB-02 | Schema constraints | Count and validate constraints | Constraints are validated and enforce relationships | 23 tables, 23 primary keys, 32 foreign keys (0 unvalidated), 14 unique constraints, 26 check constraints, 69 indexes, 0 unvalidated constraints | PASS | None | N/A | Review query plans and business-level relationships separately | Passed |
| DB-03 | Row-level integrity/concurrency | Find every orphan and test concurrent writes | No orphan records or race-created inconsistencies | No row-by-row orphan audit or concurrent test was run | NOT TESTED | Medium | Phase scope was read-only and no dedicated isolated DB was available | Run application-level integrity and concurrency tests on an isolated database | Not retested |

## 9. Performance testing report

Ten sequential local GET requests were measured per endpoint. This is a
low-volume development observation, not a load test or production benchmark.

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| PERF-01 | Products API | 10 local reads | Stable, acceptable local response times | Median 48 ms; p95 144 ms; max 144 ms (local sample only) | PASS | None | N/A | Benchmark with representative data and production-like infrastructure | Sample completed |
| PERF-02 | Categories API | 10 local reads | Stable, acceptable local response times | Median 28 ms; p95 45 ms; max 45 ms (local sample only) | PASS | None | N/A | Benchmark with representative data and production-like infrastructure | Sample completed |
| PERF-03 | Platform capacity | Load, concurrency, memory, CPU, and bundle performance | Capacity is measured against release targets | No load, stress, memory, CPU, or bundle-size test was performed | NOT TESTED | High | No staging load-test environment/targets available | Define safe staging targets and run controlled tests | Not retested |

## 10. Production deployment readiness report

| ID | Module | Scenario | Expected | Actual | Status | Severity | Root cause | Recommendation | Retest |
|---|---|---|---|---|---|---|---|---|---|
| REL-01 | Application source control | Verify release source is represented in Git | Release commit contains all required application code | `apps/` and `services/` were untracked at audit start; `.env.example` was already modified | FAIL | High | Working tree was not release-clean/tracked | Review and commit intended source/config changes before release; preserve unrelated user changes | Not retested |
| REL-02 | Secrets/configuration | Validate production JWT, database, SMTP, Cashfree, Geoapify, CORS, and URLs | Production values are securely provisioned and validated | `.env` values were intentionally not inspected; production configuration is unknown. JWT now fails closed if absent/short | BLOCKED | High | No production secret/config inventory was authorized | Validate through secret management without exposing values; verify environment-specific origins and endpoints | Not retested |
| REL-03 | Deployment | Validate backend/frontend deployment, HTTPS, backup, rollback, monitoring | Reproducible deployment and recovery process exists | Compose includes PostgreSQL/Redis; Netlify config exists; backend deployment, backup/restore, rollback, and monitoring were not validated | BLOCKED | High | Deployment environment/runbooks unavailable | Document and rehearse production deploy, backup/restore, rollback, and monitoring | Not retested |
| REL-04 | Builds | Validate release builds | Frontend production build and backend build/tests succeed | Backend Maven test suite passed; frontend TypeScript check passed; frontend production build was not rerun during this audit | BLOCKED | Medium | Final frontend production build not run in this audit | Run frontend production build in release pipeline | Backend retested; frontend build not retested |
| REL-05 | Runtime activation | Load JWT security fixes into running backend | Deployed process uses patched code and valid key | Existing local backend was not restarted | BLOCKED | High | Restart was not performed during audit | Restart/redeploy with valid `JWT_SECRET`, then verify health and authentication | Not retested at runtime |
| REL-06 | Release decision | Satisfy all Version 1 acceptance criteria | Critical workflows/security/payment/database/deployment checks complete | NOT READY: security fixes are tested, but critical user/payment workflows and production controls remain unverified | FAIL | HIGH | Multiple release-critical checks are blocked or not tested | Close all blocked/high items and rerun regression tests before release | Release retest required |

## Validation record

- Backend: `mvn test` — 73 tests passed, zero failures/errors, using a temporary
  test-only JWT secret.
- JWT-focused regression tests — 5 tests passed.
- Payment/refund/settlement-focused tests — 14 tests passed.
- Frontend: `npm run typecheck` passed.
- `git diff --check` passed.
- Local smoke/API/database checks were performed as described above.
- No live payment, payout, refund, email, deployment, destructive DB action, or
  load test was performed.

## Release blockers and next steps

1. Make the intended application source part of a reviewed release commit; do
   not commit secrets or overwrite unrelated existing work.
2. Provide and validate production secrets/configuration using secret management.
   In particular, set a unique `JWT_SECRET` of at least 64 bytes before starting
   the patched backend.
3. Restart/redeploy the backend and recheck health/authentication after the
   JWT changes are loaded.
4. Run authenticated customer, seller, admin, and courier workflows with
   dedicated synthetic accounts and a safe test mailbox.
5. Execute approved Cashfree sandbox payment, verification, refund, and payout
   scenarios without using live credentials or real funds.
6. Run full API, row-integrity/concurrency, frontend production-build, and
   controlled staging performance checks.
7. Confirm production HTTPS/CORS, image persistence, backups, rollback,
   monitoring, and recovery procedures.

Until these items are completed and retested, the application should not be
marked production-ready.
