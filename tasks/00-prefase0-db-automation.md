# Task 00 - Pre-Fase 0: DB Automation (Oracle in Docker)

Goal: Automate creation of Oracle DB schema, application user, and grant required privileges inside a Dockerized Oracle instance so Flyway migrations and the application can run.

Reference: See `PLANTECNICO_V2.md` Pre-Fase 0 for rationale and exact migration filenames (`V2__Add_establishments.sql`, `V3__Add_establishment_to_orders.sql`).

Why: PLANTECNICO_V2 requires Flyway migrations and a real Oracle DB (no mocks). This task ensures a reproducible local environment and CI-friendly scripts.

Files to add (explicit locations):
- `docker/oracle/README.md` (how to run locally)
- `docker/oracle/initdb/01_create_app_user.sql` (creates user and grants; mounted into container)
- `docker/oracle/initdb/02_additional_grants.sql` (additional grants if needed)
- `ci/run-oracle-and-migrate.ps1` (PowerShell helper for Windows)
- `ci/docker-compose-oracle.yml` (compose file used by CI/local helper) — see Task 05 for CI details

Steps (detailed):

1. Add SQL script `docker/oracle/initdb/01_create_app_user.sql` with (DO NOT commit real passwords - placeholders only):

```sql
-- Create user for application
-- Create application schema/user (replace password with secure secret in CI)
CREATE USER orders_app IDENTIFIED BY "${ORDERS_APP_PASSWORD}";
-- Grant connect and basic usage (we grant minimal DB privileges required by the app)
GRANT CONNECT TO orders_app;
-- Minimal privileges needed (adjust if strict env):
GRANT CREATE SESSION TO orders_app;
GRANT CREATE TABLE TO orders_app;
GRANT CREATE SEQUENCE TO orders_app;
GRANT CREATE VIEW TO orders_app;
-- Unlimited tablespace is convenient for local dev; in stricter environments replace with specific tablespace grants
GRANT UNLIMITED TABLESPACE TO orders_app;

-- Optional: grant privileges for creating triggers and procedures if required
GRANT CREATE TRIGGER TO orders_app;
GRANT CREATE PROCEDURE TO orders_app;
```

2. Docker Compose snippet (create `ci/docker-compose-oracle.yml` and optionally `docker/oracle/docker-compose-oracle.yml` for local dev):

```yaml
version: '3.8'
services:
  oracle:
    image: gvenzl/oracle-xe:23.3.0
    container_name: oracle-xe
    environment:
      - ORACLE_PASSWORD=oracle
    ports:
      - "1521:1521"
    volumes:
      # The gvenzl/oracle-xe image executes scripts placed in /opt/oracle/scripts/setup
      - ./docker/oracle/initdb:/opt/oracle/scripts/setup:ro
    healthcheck:
      test: ["CMD", "bash", "-lc", "tnsping localhost || exit 1"]
      interval: 10s
      retries: 30
```

Place the SQL file(s) in `docker/oracle/initdb/` - the image will run them at first startup. Ensure filenames execute in correct order (use numeric prefixes: 01_..., 02_...).

3. PowerShell helper `ci/run-oracle-and-migrate.ps1` (high level):

```powershell
# Start Oracle
docker compose -f ci/docker-compose-oracle.yml up -d --build

# Wait for readiness (poll port or healthcheck)
Write-Host "Waiting for Oracle to be ready..."
# Simple wait loop (improve with Test-NetConnection)
# Better: poll for TCP port or use healthcheck loop (see Task 05)
Start-Sleep -Seconds 30

# Run flyway migrate from project root (CI should inject ORDERS_APP_PASSWORD and DB connection via env)
./mvnw -B -e -q flyway:migrate

Write-Host "Flyway migrations executed"
```

Notes / Security:
- Use `gvenzl/oracle-xe` (lightweight XE) or another image that supports init scripts. Confirm the image version in `ci/docker-compose-oracle.yml`.
- Do NOT hardcode passwords in committed SQL files. Use environment interpolation supported by the image or CI to inject `ORDERS_APP_PASSWORD` as a secret.
- For local development you can provide a `.env` file (gitignored) that defines `ORDERS_APP_PASSWORD`.
- Review privileges and tighten for production (avoid UNLIMITED TABLESPACE in production).

Acceptance Criteria:
1. `ci/docker-compose-oracle.yml` starts an Oracle XE container that runs init scripts from `docker/oracle/initdb/`.
2. After startup, the `orders_app` user exists and has the privileges listed in `docker/oracle/initdb/01_create_app_user.sql`.
3. Running `./mvnw -B -q flyway:migrate` from project root against the container applies `V1`..`Vn` migrations including `V2__Add_establishments.sql` and `V3__Add_establishment_to_orders.sql`.
4. All credentials are injected via environment variables in CI (no plaintext credentials committed).

---
