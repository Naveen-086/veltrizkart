# Container and CI setup

## What this provides

- Docker images for the Spring Boot backend and Next.js frontend.
- A separate Compose file that runs the application with PostgreSQL, Redis, and persistent product-image storage.
- GitHub Actions checks for backend tests, frontend lint/type-check, and both production container builds.

Pull requests and normal pushes run checks and build containers without
deployment credentials. The selected hosted deployment is Railway for the
backend and Netlify for the frontend; follow
[railway-netlify-deployment.md](railway-netlify-deployment.md).

The workflow still contains a manually triggered AWS test-deployment job. It
does not deploy to Railway or Netlify; do not select it for the current setup.

## GitHub Actions

The workflow at `.github/workflows/ci.yml` runs for pull requests and pushes. It uses read-only repository permissions and does not receive AWS credentials.

## Run the application containers locally

Run these commands from the repository root in PowerShell. Create a local `.env` from `.env.example` and set strong local values first. Do not commit `.env`.

```powershell
Copy-Item .env.example .env
```

Set the following values in `.env` for the Compose application:

- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `JWT_SECRET` (at least 64 random bytes)
- `NEXT_PUBLIC_API_BASE_URL` (for local testing, `http://localhost:8081`)
- `NEXT_PUBLIC_APP_URL` (for local testing, `http://localhost:3000`)

By default, Compose creates a separate local PostgreSQL volume. To use an
existing PostgreSQL container on Docker Desktop, set `DATABASE_URL` to
`jdbc:postgresql://host.docker.internal:5432/veltrizkart?options=-c%20TimeZone=Asia/Kolkata`
and set `DATABASE_USERNAME` and `DATABASE_PASSWORD` to that database's
credentials. Keep these values in the ignored local `.env` file, not in Git.
Local product-image files are stored under
`services/backend/uploads/product-images` and mounted into the backend
container, so images from an existing local database remain available.

Then start and inspect the stack:

```powershell
docker compose -f infrastructure/docker/compose/docker-compose.app.yml config
docker compose -f infrastructure/docker/compose/docker-compose.app.yml up --build -d
docker compose -f infrastructure/docker/compose/docker-compose.app.yml ps
docker compose -f infrastructure/docker/compose/docker-compose.app.yml logs -f backend frontend
```

Open `http://localhost:3000`. The backend health endpoint is `http://localhost:8081/actuator/health`.
Stop the containers but preserve named volumes with:

```powershell
docker compose -f infrastructure/docker/compose/docker-compose.app.yml down
```

To delete the local test database and uploaded images too, use `down --volumes`; this permanently deletes those local test data volumes.

## Deployment notes

The local Compose setup is for validation and is not the hosted deployment.
The old AWS single-instance pilot guide is retained for reference at
[aws-test-deployment.md](aws-test-deployment.md), but it is not the current
deployment plan.

The frontend API URL and Content Security Policy are embedded at build time.
Set `NEXT_PUBLIC_API_BASE_URL` in Netlify to the public Railway API origin
before deploying. Set the backend `CORS_ALLOWED_ORIGINS` to the exact Netlify
site origin.

The backend's public health endpoint returns only status; detailed health
output is disabled. Railway database backups and persistent product-image
storage must be configured separately.
