# Container and CI setup

## What this provides

- Docker images for the Spring Boot backend and Next.js frontend.
- A separate Compose file that runs the application with PostgreSQL, Redis, and persistent product-image storage.
- GitHub Actions checks for backend tests, frontend lint/type-check, and both production container builds.

Pull requests and normal pushes run checks and build containers without AWS access. The workflow also has an explicitly manual test-deployment path; it runs only when `deploy_test` is selected on `main` and the AWS setup in [aws-test-deployment.md](aws-test-deployment.md) is complete.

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

## AWS test deployment caveats

The local Compose setup is for validation and is not the public deployment. The AWS test uses a separate Compose file with Caddy/TLS and is described in [aws-test-deployment.md](aws-test-deployment.md).

Frontend API URL and Content Security Policy are embedded when the frontend image is built. Build that image with the public HTTPS API URL that browsers will reach. Backend CORS must use the exact frontend origin. Both PostgreSQL and Redis are private to the Compose network and have no published host ports.

The backend's public health endpoint returns only status; detailed health output is disabled. Product images and database data persist on the EC2 instance and still need backups if they matter.
