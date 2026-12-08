# ConcertSafe

Multi-tenant (SaaS) concert seat reservation service that handles concurrent booking requests safely:
when many users try to reserve the same seat at once, exactly one succeeds and the rest get a conflict.

- Two organizations (tenants) share the system; neither can read or change the other's data.
- Users log in with JWT tokens and have a role: **ADMIN** (organizer staff) or **CUSTOMER**.
- Each organization configures its own rule (max seats per reservation), applied by the reservation module.
- The whole system (API + PostgreSQL) starts in Docker with one command and is configured via environment variables.

Documents:
- Stage I design document: [1-etapas-projektavimo-dokumentas.pdf](1-etapas-projektavimo-dokumentas.pdf)
- **Stage III architecture document:** [docs/architekturos-dokumentas.pdf](docs/architekturos-dokumentas.pdf)
- Quality attribute results: [docs/quality-attribute-results.md](docs/quality-attribute-results.md)

## Requirements

| Tool | Version | Needed for |
|------|---------|------------|
| Docker | 29.x | running the system (Docker Desktop, or colima on macOS) |
| Docker Compose | 2.x+ | `docker compose` – bundled with Docker Desktop; with colima: `brew install docker-compose` (then use `docker-compose`) |
| JDK | 21 | only for running the tests or the app outside Docker (`java -version` must report 21) |
| Maven | — | not needed, the bundled wrapper `./mvnw` downloads Maven 3.9.11 |

Used inside the project: Spring Boot 4.1.2, Spring Security (JWT), PostgreSQL 17.6 (Docker image `postgres:17.6`),
Flyway, JUnit 5, Testcontainers. Runtime image: `eclipse-temurin:21-jre`. No external API keys are needed.

## Run (Docker, one command)

One-time setup – create the configuration file and set your own JWT secret in it:

```bash
cp .env.example .env
```

Start the whole system (PostgreSQL + API):

```bash
docker compose up --build
```

(With colima and the standalone Compose binary, the same command is `docker-compose up --build`.)

The API is on http://localhost:8080. Stop with Ctrl+C; `docker compose down -v` also deletes the database
(the next start recreates it with clean demo data).

### Configuration via environment variables

| Variable | Used by | Meaning |
|----------|---------|---------|
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | postgres + app | database name and credentials |
| `DB_HOST`, `DB_PORT` | app | set by [compose.yaml](compose.yaml) to the `postgres` container |
| `JWT_SECRET` | app | key that signs login tokens (≥ 32 characters); **required**, compose refuses to start without it |
| `JWT_TTL` | app | token lifetime, e.g. `1h` |
| `APP_PORT`, `DB_PORT` | host | ports published on your machine (default 8080 and 5432) |

Flow: `.env` → [compose.yaml](compose.yaml) `environment:` → container environment →
[application.properties](src/main/resources/application.properties) (`${DB_HOST}`, `${JWT_SECRET}`, …).
Check what a container received: `docker compose exec app env`.

### Running the app outside Docker (IntelliJ)

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

Without environment variables the app uses the local defaults from `application.properties`
(database on localhost:5432, a development-only JWT secret).

### Stateless API

The API keeps no session or user data in server memory. Every request carries its login token; the server checks
the token's signature with `JWT_SECRET` and reads the user, tenant and role from it, and all other data is read
from PostgreSQL. A token therefore keeps working after the app container is restarted
(`docker compose restart app`), and any number of app instances could serve requests.

If you use **colima** instead of Docker Desktop, export these before running the tests:

```bash
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## Tests

```bash
./mvnw test
```

Tests start their own throw-away PostgreSQL 17.6 container (Testcontainers) and reset the demo data
before every test. 33 tests:

| Test class | What it checks |
|------------|----------------|
| `ReservationServiceTest` | normal reservation; **20 concurrent requests for one seat → exactly 1 success, 19 conflicts**; all-or-nothing when a seat is missing or taken; cancel frees seats; duplicate seats rejected |
| `ConcurrencyQualityTest` | quality attribute: 20, 100 and 200 concurrent requests for one seat, 3 rounds each → always exactly 1 success, N-1 conflicts, 1 active reservation |
| `TenantIsolationTest` | a logged-in tenant-b user cannot read seats, reserve seats or cancel reservations of tenant-a's concert |
| `RoleAccessTest` | ADMIN may list all reservations of their tenant, CUSTOMER gets 403; customers cancel only their own reservations, admins any of their tenant |
| `TenantSettingsTest` | the same 3-seat request passes for tenant-a (limit 4) and fails for tenant-b (limit 2); after admin-a lowers tenant-a's limit only tenant-a changes; customers can't change settings |
| `MaxSeatsPerReservationRuleTest` | unit test of the rule on its own (no Spring, no database) |
| `AuthenticationTest` | login returns a token with tenant and role; wrong password, missing token and tampered token → 401 |
| `ReservationApiTest` | HTTP status codes and JSON bodies: 200, 201, 409, 404, 400 |
| `ConcertSafeApplicationTests` | schema and demo data are created |

## Demo data

Loaded by Flyway migrations in [db/migration](src/main/resources/db/migration):

| Tenant | Concert | Seats |
|--------|---------|-------|
| `tenant-a` | `concert-101` | A1–A10, all AVAILABLE |
| `tenant-b` | `concert-201` | B1–B5, all AVAILABLE |

Users ([V3__users.sql](src/main/resources/db/migration/V3__users.sql)). **All demo users have the password `demo123`.**

| Tenant | Role | Usernames |
|--------|------|-----------|
| `tenant-a` | ADMIN | `admin-a` |
| `tenant-a` | CUSTOMER | `customer-1` … `customer-100` |
| `tenant-b` | ADMIN | `admin-b` |
| `tenant-b` | CUSTOMER | `customer-b1` … `customer-b5` |

## API

Log in first. Every other request needs the returned token in the header `Authorization: Bearer <token>`.
The tenant and the customer are taken from the token, so a user can only act within their own organization.

| Method | Path | Body | Success |
|--------|------|------|---------|
| POST | `/auth/login` | `{"username", "password"}` | 200, `{token, tenantId, role, expiresInSeconds}` |
| GET | `/concerts/{concertId}/seats` | – | 200, list of `{seatId, status}` |
| POST | `/reservations` | `{"concertId", "seatIds": [...]}` | 201, `{reservationId, status: "RESERVED", customerId, seatIds}` |
| DELETE | `/reservations/{reservationId}` | – | 200, `{reservationId, status: "CANCELLED", customerId, seatIds}` |
| GET | `/reservations` | – | **ADMIN only**: 200, all reservations of the admin's tenant |
| GET | `/settings` | – | 200, `{tenantId, maxSeatsPerReservation}` of the caller's tenant |
| PUT | `/settings` | `{"maxSeatsPerReservation": 1..10}` | **ADMIN only**: 200, the changed settings |

Roles:

| Action | CUSTOMER | ADMIN |
|--------|----------|-------|
| view seats, reserve | ✔ own tenant | ✔ own tenant |
| cancel a reservation | only own (else 404) | any of own tenant |
| list all reservations | ✘ 403 | ✔ own tenant |
| view settings | ✔ own tenant | ✔ own tenant |
| change settings | ✘ 403 | ✔ own tenant |

Tenant settings ([V4__tenant_settings.sql](src/main/resources/db/migration/V4__tenant_settings.sql)):
`tenant-a` allows at most **4** seats per reservation, `tenant-b` at most **2**. The reservation module applies
the caller's tenant setting through the `ReservationRule` classes in
[service/rules](src/main/java/lt/concertsafe/service/rules).

Errors return `{"status": "...", "message": "..."}`:

| Code | When |
|------|------|
| 400 BAD_REQUEST | empty seat list, missing field, same seat twice, setting out of range |
| 401 UNAUTHORIZED | wrong username/password, missing, invalid or expired token |
| 403 FORBIDDEN | logged in, but the role may not do this |
| 422 RULE_VIOLATION | the request breaks the tenant's rule, e.g. more seats than the tenant allows |
| 404 NOT_FOUND | concert/seat/reservation does not exist, **belongs to another tenant**, or (for customers) belongs to another customer |
| 409 CONFLICT | a requested seat is already reserved (nothing is reserved), or reservation already cancelled |

## Demo

With the system running (`docker compose up`), in a second terminal. Both scripts reset the demo data first,
can be run repeatedly, and accept another address via `API=http://localhost:18080 ./script.sh`.

### SaaS features: login, isolation, roles, tenant setting, stateless API

```bash
./saas-demo.sh
```

[saas-demo.sh](saas-demo.sh) shows, with the HTTP code of every response:

| Step | What happens | Expected |
|------|--------------|----------|
| 1. Login | admin-a logs in; wrong password; request without token | 200 with token (tenant + role); 401; 401 |
| 2. Tenant isolation | tenant-b users read / reserve / cancel tenant-a data using tenant-a's ids | 404, 404, 404; admin-b's list is empty |
| 3. Roles | list all reservations as customer vs admin; customer cancels another customer's reservation; customer changes settings | 403 vs 200; 404; 403 |
| 4. Tenant setting | 3 seats: tenant-a (limit 4) vs tenant-b (limit 2); admin-a sets limit 2; tenant-a 3 seats again; tenant-b unchanged | 201 vs 422; 200; 422; tenant-b still 2, 2 seats → 201 |
| 5. Stateless API | `docker compose restart app`, then reuse admin-a's old token | 200 |

### Concurrency scenario from the design document

```bash
./demo.sh
```

[demo.sh](demo.sh) resets the data, logs in 101 users and runs the scenario from the design document: 205 requests,
including 100 simultaneous requests for one seat. Expected result: 5 succeed (201), 200 are rejected
(409 / 404), and no seat ends up with more than one active reservation.

Single requests by hand:

```bash
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" \
  -d '{"username":"customer-25","password":"demo123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" localhost:8080/concerts/concert-101/seats

curl -X POST localhost:8080/reservations -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","seatIds":["A1","A2"]}'

curl -X DELETE localhost:8080/reservations/1 -H "Authorization: Bearer $TOKEN"
```

To look at the database while the system runs: connect any SQL client to `localhost:5432`, database
`concertsafe`, user/password `concertsafe` (values from `.env`), or use psql in the container:
`docker compose exec postgres psql -U concertsafe -d concertsafe`.

To start again from a completely empty database: `docker compose down -v`.

## Quality attribute: data integrity under concurrent reservations

Goal from the stage I design (section 4): when N requests reserve the same free seat at the same moment, exactly one
succeeds, N-1 get 409 CONFLICT, and the database holds exactly one active reservation for that seat.

Repeat the experiment against the running system (`docker compose up`), in a second terminal:

```bash
./quality-test.sh
```

It logs in 100 customers and runs N = 20, 100 and 200 simultaneous HTTP requests for seat A1, 3 rounds each from
clean data, checks the HTTP responses and the database, measures response times and writes the table to
**[docs/quality-attribute-results.md](docs/quality-attribute-results.md)** (latest committed result: all 9 rounds passed).
The same criterion is also checked automatically by `ConcurrencyQualityTest` in `./mvnw test`.

## Code structure

```
src/main/java/lt/concertsafe/
  api/         HTTP layer: controllers, request/response records, exception → status code mapping
  security/    JWT login: SecurityConfig (rules, stateless), LoginService, TokenService, CurrentUser
  service/     business logic: ReservationService (core module), ConcertService, TenantSettingsService, exceptions
  service/rules/  per-tenant reservation rules: ReservationRule interface, MaxSeatsPerReservationRule
  domain/      JPA entities: Concert, Seat, Reservation, ReservationSeat, User, TenantSettings
  repository/  Spring Data repositories; SeatRepository.findAndLockSeats does SELECT ... FOR UPDATE
src/main/resources/db/migration/   Flyway SQL: V1 schema, V2 demo data, V3 users, V4 tenant settings
```

How concurrency is handled: `ReservationService.reserve` runs in one transaction and locks the requested
seat rows (`SELECT ... FOR NO KEY UPDATE`, ordered by id). Concurrent requests for the same seat wait for
the lock, then see the seat as RESERVED and get 409. A partial unique index on `reservation_seats(seat_id) WHERE active`
is a second safety net in the database itself.
