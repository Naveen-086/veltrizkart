# VeltrizKart deployment: Railway backend + Netlify frontend

This guide deploys the Spring Boot API to Railway and the Next.js app to
Netlify. It uses dashboard setup; no CLI or AWS credentials are needed.

## Important limitations

- Railway and Netlify are separate hosted services and may charge for usage.
  Check their current plans, trial limits, and usage pages before deploying.
- Product images are currently stored on the backend filesystem. Add a Railway
  volume mounted at `/var/lib/veltrizkart/product-images` before accepting
  uploads. This is persistent service storage, not S3 or a backup. Keep one
  backend replica while relying on a single attached volume.
- Use a Railway PostgreSQL service and Redis service, not a local database.
  Configure backups and practice a restore before storing real customer data.
- Start with Cashfree sandbox keys and test accounts only. This guide does not
  certify the app for production payments or high availability.

## 1. Create Railway services

1. Sign in to Railway and create a project from the VeltrizKart GitHub
   repository. Do not provide AWS access keys or paste application secrets into
   chat.
2. Add a PostgreSQL service and a Redis service to the project. Keep them
   private to the Railway project; do not generate public database endpoints
   unless there is a specific need.
3. Add a backend service from the same GitHub repository. Set its root
   directory to `/services/backend`; Railway should detect the existing
   `Dockerfile` there. Deployments should build the service's Dockerfile.
4. In the backend service settings, set the health-check path to
   `/actuator/health`. Generate a Railway domain under Networking, then copy
   that public HTTPS origin (without a trailing slash).
5. Add a Railway volume to the backend service, mounted at
   `/var/lib/veltrizkart/product-images`. Keep one backend replica with this
   volume.

The backend's production profile binds to Railway's injected `PORT`. Do not
hard-code `PORT` in the dashboard. The Docker health check uses that same port.

## 2. Configure Railway backend variables

In the backend service's Variables tab, add these values. For database and
Redis values, use Railway's **reference variable** picker to select the
PostgreSQL or Redis service, rather than copying credentials.

| Variable | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}?options=-c%20TimeZone=Asia%2FKolkata` |
| `DATABASE_USERNAME` | Reference `${{Postgres.PGUSER}}` |
| `DATABASE_PASSWORD` | Reference `${{Postgres.PGPASSWORD}}` |
| `REDIS_HOST` | Reference `${{Redis.REDISHOST}}` |
| `REDIS_PORT` | Reference `${{Redis.REDISPORT}}` |
| `REDIS_USERNAME` | Reference `${{Redis.REDISUSER}}` if the Redis service provides it; otherwise leave unset |
| `REDIS_PASSWORD` | Reference `${{Redis.REDISPASSWORD}}` if the Redis service provides it; otherwise leave unset |
| `JWT_SECRET` | A unique random secret of at least 64 bytes; generate and enter it in Railway |
| `FRONTEND_URL` | The Netlify production site origin, such as `https://your-site.netlify.app` |
| `CORS_ALLOWED_ORIGINS` | The same Netlify production site origin, no trailing slash |
| `BREVO_API_KEY` | Brevo API key for activation emails over HTTPS; do not use the SMTP key |
| `SMTP_FROM` | Verified sender email address in Brevo |
| `SMTP_FROM_NAME` | Optional sender display name; defaults to `VeltrizKart` |
| `PRODUCT_IMAGE_STORAGE_DIR` | `/var/lib/veltrizkart/product-images` |
| `INITIAL_ADMIN_EMAIL` | Your administrator email, for first startup only |
| `INITIAL_ADMIN_PASSWORD` | Unique password, 16-72 UTF-8 bytes, for first startup only |
| `CASHFREE_ENVIRONMENT` | `sandbox` |
| `CASHFREE_API_URL` | `https://sandbox.cashfree.com` |
| `CASHFREE_PAYOUT_ENVIRONMENT` | `sandbox` |

Use the exact database and Redis service names that appear in Railway references;
if your service names are not `Postgres` and `Redis`, select the matching
references in the dashboard. If Railway displays different Redis variable
names, use the corresponding host, port, username, and password variables.

Add Cashfree sandbox credentials only if you are testing checkout or payouts.
Customer activation emails use Brevo's HTTPS API, so set `BREVO_API_KEY` and a
verified `SMTP_FROM` sender. Railway Free, Trial, and Hobby plans block outbound
SMTP; other mail flows that still use SMTP require a Railway plan that permits it.
Add Geoapify variables only if that integration is being tested.
Never put credentials in `NEXT_PUBLIC_*` variables, source files, or Git.

Deploy the backend and wait for `/actuator/health` to pass before proceeding.
After it starts, sign in with the bootstrapped administrator and verify access.
Then remove `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD` from Railway
Variables and redeploy. The app refuses production startup if no enabled admin
exists and bootstrap credentials are absent.

## 3. Connect the frontend to Netlify

1. In Netlify, add a new site by importing the same GitHub repository.
2. The root [`netlify.toml`](../../netlify.toml) sets the base directory to
   `apps/frontend`; keep that setting. Netlify's current Next.js adapter is
   automatically detected. Do not add the retired `@netlify/plugin-nextjs`
   plugin manually.
3. In Site configuration → Environment variables, add:

   | Variable | Value |
   |---|---|
   | `NEXT_PUBLIC_API_BASE_URL` | Railway backend HTTPS origin, for example `https://your-api.up.railway.app` |
   | `NEXT_PUBLIC_APP_URL` | Netlify production site origin, without a trailing slash |

   These are public build-time settings, not secrets. The API URL is embedded
   into the frontend build and its Content Security Policy, so set it before
   deploying and redeploy after changing it.
4. Trigger a Netlify deploy and wait for the deploy summary to show success.
   Open the Netlify site and check that public catalog pages load.

For a custom domain, add and verify the domain in Netlify, then update Railway's
`FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`, and Netlify's `NEXT_PUBLIC_APP_URL` to
the final HTTPS origin and redeploy both services. Do not allow arbitrary
origins just to make preview deployments work.

## 4. Smoke-test before inviting users

1. Open `https://<railway-domain>/actuator/health`; it should return `UP`
   without exposing detailed dependency information.
2. Open the Netlify site and test catalog, registration, login, product-image
   upload, and image display.
3. Check browser developer tools for CORS errors and failed API requests.
4. Test customer, seller, admin, and courier workflows with dedicated test
   accounts. Test Cashfree sandbox flows only.
5. Restart/redeploy the backend and confirm uploaded images remain available
   through the Railway volume.
6. Configure database backup/restore and a spending alert in each provider.

## Troubleshooting

- **Railway health check fails:** check deployment logs for missing production
  variables, database/Redis reference values, or migrations. Confirm the
  service is using the Dockerfile and `PORT` is not overridden.
- **Netlify calls localhost:** set `NEXT_PUBLIC_API_BASE_URL` in the Netlify
  site's production build environment and trigger a fresh deploy.
- **Browser reports CORS:** make `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS`
  exactly match the deployed Netlify origin, including `https://` and excluding
  a trailing slash; redeploy Railway.
- **Images disappear after deploy:** verify the Railway volume is attached at
  exactly `/var/lib/veltrizkart/product-images`. The current app does not use
  S3.
- **Netlify deploy fails:** inspect the Netlify build log and ensure the
  repository-level Netlify configuration is being detected with
  `apps/frontend` as the base directory.

## AWS workflow

The repository still contains a manually triggered AWS test-deployment
workflow. Do not run it for this Railway/Netlify deployment. It does not deploy
to either Railway or Netlify.
