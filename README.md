# ConcertSafe

Concert seat reservation module that handles concurrent booking requests safely: when many users
try to reserve the same seat at once, exactly one succeeds and the rest get a conflict.
Two tenants (organizers) share the system, and neither can read or change the other's data.

Design document (stage I): [1-etapas-projektavimo-dokumentas.pdf](1-etapas-projektavimo-dokumentas.pdf).

## Requirements

| Tool | Version | Notes |
|------|---------|-------|
| JDK | 21 | `java -version` must report 21 |
| Docker | 29.x | Docker Desktop or colima; runs PostgreSQL and the test database |
| Docker Compose | 2.x+ | bundled with Docker Desktop; with colima: `brew install docker-compose` |
| Maven | — | not needed, the bundled wrapper `./mvnw` downloads Maven 3.9.11 |

Used inside the project: Spring Boot 4.1.2, PostgreSQL 17.6 (Docker image `postgres:17.6`),
Flyway, JUnit 5, Testcontainers. No API keys are needed.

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
(schema + demo data) and starts the API on http://localhost:8080. Stopping the app (Ctrl+C) also stops the database.

Configuration: [application.properties](src/main/resources/application.properties). Database credentials
are in `compose.yaml` and are picked up automatically, so nothing needs to be configured by hand.

## Tests

```bash
./mvnw test
```

Tests start their own throw-away PostgreSQL 17.6 container (Testcontainers) and reset the demo data
before every test. 30 tests:

| Test class | What it checks |
|------------|----------------|
| `ReservationServiceTest` | normal reservation; **20 concurrent requests for one seat → exactly 1 success, 19 conflicts**; all-or-nothing when a seat is missing or taken; cancel frees seats; duplicate seats rejected |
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

With the app running, in a second terminal:

```bash
./demo.sh
```

[demo.sh](demo.sh) resets the data, logs in 101 users and runs the scenario from the design document: 205 requests,
including 100 simultaneous requests for one seat. Expected result: 5 succeed (201), 200 are rejected
(409 / 404), and no seat ends up with more than one active reservation. It can be run repeatedly.
If the app runs on another port: `API=http://localhost:18080 ./demo.sh`.

Single requests by hand:

```bash
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" \
  -d '{"username":"customer-25","password":"demo123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" localhost:8080/concerts/concert-101/seats

curl -X POST localhost:8080/reservations -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","seatIds":["A1","A2"]}'

curl -X DELETE localhost:8080/reservations/1 -H "Authorization: Bearer $TOKEN"
```

To look at the database while the app runs: connect any SQL client to `localhost:5432`, database
`concertsafe`, user/password `concertsafe`, or use psql in the container:
`docker-compose exec postgres psql -U concertsafe -d concertsafe`.

To start again from a completely empty database: `docker-compose down -v` (or `docker compose down -v`).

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
