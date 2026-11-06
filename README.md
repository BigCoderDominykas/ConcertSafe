# ConcertSafe

Concert seat reservation module that handles concurrent booking requests safely: when many users
try to reserve the same seat at once, exactly one succeeds and the rest get a conflict.

> Work in progress (course project, stage II). The design document is
> [1-etapas-projektavimo-dokumentas.pdf](1-etapas-projektavimo-dokumentas.pdf).

## Requirements

| Tool | Version | Notes |
|------|---------|-------|
| JDK | 21 | `java -version` must report 21 |
| Docker | 29.x | Docker Desktop or colima; used for PostgreSQL and Testcontainers |
| Docker Compose | 2.x+ | bundled with Docker Desktop; with colima: `brew install docker-compose` |
| Maven | — | not needed, the bundled wrapper `./mvnw` downloads Maven 3.10 |

PostgreSQL 17.6 runs in Docker; nothing needs to be installed locally.

If you use **colima** instead of Docker Desktop, export these before running tests:

```bash
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## Run

```bash
./mvnw spring-boot:run
```

This one command starts PostgreSQL from [compose.yaml](compose.yaml), applies the Flyway migrations
(schema + demo data) and starts the API on http://localhost:8080.

To reset to clean demo data: `docker-compose down -v` (or `docker compose down -v`), then run again.

## Tests

```bash
./mvnw test
```

Integration tests start their own throw-away PostgreSQL 17.6 container via Testcontainers.

## Demo data

Loaded by [V2__seed_data.sql](src/main/resources/db/migration/V2__seed_data.sql):

| Tenant | Concert | Seats |
|--------|---------|-------|
| `tenant-a` | `concert-101` | A1–A10, all AVAILABLE |
| `tenant-b` | `concert-201` | B1–B5, all AVAILABLE |

Customers (`customer-1` … `customer-100`) are plain identifiers passed in requests; there is no login in this stage.
