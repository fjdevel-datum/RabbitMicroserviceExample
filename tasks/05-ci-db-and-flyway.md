# Task 05 - CI Helper: Start DB in Docker and Run Flyway Migrations


Goal: Provide scripts to bootstrap Oracle in Docker for CI/local dev and run Flyway migrations automatically. The scripts should be idempotent and suitable for CI pipelines on Windows and Linux runners.

Detailed steps and files to add (exact paths):

1. `ci/docker-compose-oracle.yml` (CI compose file)
  - Uses `gvenzl/oracle-xe` (pin a known tag), mounts `./docker/oracle/initdb:/opt/oracle/scripts/setup:ro`, and exposes 1521.

2. `ci/run-oracle-and-migrate.ps1` (Windows PowerShell)
  - Starts compose, waits for readiness (Test-NetConnection), runs Flyway migrate with credentials from env vars, runs mvnw tests, tears down compose.

3. `ci/wait-for-oracle.ps1` (helper) and `ci/wait-for-oracle.sh` (POSIX helper)
  - Poll TCP 1521 and/or attempt a lightweight connection using `sqlplus` or `tnsping` if available. Return non-zero if timeout.

4. `ci/.env.ci.example` - example environment variables (do not include secrets):
  - ORDERS_APP_PASSWORD=OrdersAppPwd1
  - ORACLE_SID=XEPDB1
  - FLYWAY_URL=jdbc:oracle:thin:@//localhost:1521/XEPDB1
  - FLYWAY_USER=orders_app

PowerShell runner example (improved):
```powershell
param(
  [string]$composeFile = "ci/docker-compose-oracle.yml",
  [int]$timeoutSeconds = 300
)

Write-Host "Starting Oracle via docker-compose..."
docker compose -f $composeFile up -d --build

# Wait for port 1521 to be open
$start = Get-Date
while ((Get-Date) - $start).TotalSeconds -lt $timeoutSeconds) {
   $conn = Test-NetConnection -ComputerName localhost -Port 1521
   if ($conn.TcpTestSucceeded) { Write-Host "Oracle is accepting TCP connections"; break }
   Start-Sleep -Seconds 5
}

if ((Get-Date) - $start).TotalSeconds -ge $timeoutSeconds) { throw "Oracle did not start in time" }

# Run Flyway using env vars provided by CI
./mvnw -B -q -Dflyway.url=$env:FLYWAY_URL -Dflyway.user=$env:FLYWAY_USER -Dflyway.password=$env:ORDERS_APP_PASSWORD flyway:migrate

# Run tests
./mvnw -B -q test

# Tear down
docker compose -f $composeFile down -v
```

CI integration notes:
- In GitHub Actions or other CI, add a job step to checkout, set env vars (from secrets), and run `ci/run-oracle-and-migrate.ps1` (on Windows runner) or equivalent shell script on Linux.
- Pin the oracle image tag to avoid surprises.

Acceptance criteria:
1. `ci/run-oracle-and-migrate.ps1` is runnable locally (with `ci/.env.ci` provided) and in CI via configured secrets.
2. Flyway migrations apply successfully in CI and integration tests run and pass.
3. No plaintext credentials are committed; CI injects secrets.

Security note:
- Use CI secrets for DB credentials and do not commit secrets or example `.env` files containing real passwords.

