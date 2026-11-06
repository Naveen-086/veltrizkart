# Demo Catalog

The demo catalog is added through the same admin and seller APIs used by the application. The script creates four categories, onboards and approves a local demo seller when needed, submits four sample products with Pexels image URLs, verifies the images, approves the products, and checks that they are visible through the public catalog API. It is additive and can be run again without duplicating its categories or products.

Start PostgreSQL, Redis, and the backend, then provide credentials for an existing administrator and a password for the demo seller. The seller email defaults to `sample.seller@veltrizkart.test`; set `DEMO_SELLER_EMAIL` to use another unused address.

In PowerShell, set `DEMO_ADMIN_EMAIL`, `DEMO_ADMIN_PASSWORD`, and `DEMO_SELLER_PASSWORD` in the local shell, then run:

```powershell
cd apps/frontend
npm run seed:demo
```

The seller password is needed again on subsequent runs so the script can authenticate as that seller. The script does not store credentials in project files. Set `NEXT_PUBLIC_API_BASE_URL` if the backend is not at `http://localhost:8081`.