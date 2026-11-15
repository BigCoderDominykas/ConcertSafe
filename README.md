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
before every test. 15 tests:

| Test class | What it checks |
|------------|----------------|
| `ReservationServiceTest` | normal reservation; **20 concurrent requests for one seat → exactly 1 success, 19 conflicts**; all-or-nothing when a seat is missing or taken; cancel frees seats; duplicate seats rejected |
| `TenantIsolationTest` | tenant-b cannot read seats, reserve seats or cancel reservations of tenant-a's concert |
| `ReservationApiTest` | HTTP status codes and JSON bodies: 200, 201, 409, 404, 400 |
| `ConcertSafeApplicationTests` | schema and demo data are created |

## Demo data

Loaded by [V2__seed_data.sql](src/main/resources/db/migration/V2__seed_data.sql):

| Tenant | Concert | Seats |
|--------|---------|-------|
| `tenant-a` | `concert-101` | A1–A10, all AVAILABLE |
| `tenant-b` | `concert-201` | B1–B5, all AVAILABLE |

Customers (`customer-1` … `customer-100`) are plain identifiers sent in requests; there is no login in this stage.

## API

Every request must have the header `X-Tenant-Id` (`tenant-a` or `tenant-b`).

| Method | Path | Body | Success |
|--------|------|------|---------|
| GET | `/concerts/{concertId}/seats` | – | 200, list of `{seatId, status}` |
| POST | `/reservations` | `{"concertId", "customerId", "seatIds": [...]}` | 201, `{reservationId, status: "RESERVED", seatIds}` |
| DELETE | `/reservations/{reservationId}` | – | 200, `{reservationId, status: "CANCELLED", seatIds}` |

Errors return `{"status": "...", "message": "..."}`:

| Code | When |
|------|------|
| 400 BAD_REQUEST | missing header, empty seat list, missing field, same seat twice |
| 404 NOT_FOUND | concert/seat/reservation does not exist **or belongs to another tenant** |
| 409 CONFLICT | a requested seat is already reserved (nothing is reserved), or reservation already cancelled |

## Demo

With the app running, in a second terminal:

```bash
./demo.sh
```

[demo.sh](demo.sh) resets the data and runs the scenario from the design document: 205 requests,
including 100 simultaneous requests for one seat. Expected result: 5 succeed (201), 200 are rejected
(409 / 404), and no seat ends up with more than one active reservation. It can be run repeatedly.

Single requests by hand:

```bash
curl -H "X-Tenant-Id: tenant-a" localhost:8080/concerts/concert-101/seats

curl -X POST localhost:8080/reservations -H "X-Tenant-Id: tenant-a" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","customerId":"customer-25","seatIds":["A1","A2"]}'

curl -X DELETE localhost:8080/reservations/1 -H "X-Tenant-Id: tenant-a"
```

To look at the database while the app runs: connect any SQL client to `localhost:5432`, database
`concertsafe`, user/password `concertsafe`, or use psql in the container:
`docker-compose exec postgres psql -U concertsafe -d concertsafe`.

To start again from a completely empty database: `docker-compose down -v` (or `docker compose down -v`).

## Code structure

```
src/main/java/lt/concertsafe/
  api/         HTTP layer: controllers, request/response records, exception → status code mapping
  service/     business logic: ReservationService (core module), ConcertService, exceptions
  domain/      JPA entities: Concert, Seat, Reservation, ReservationSeat
  repository/  Spring Data repositories; SeatRepository.findAndLockSeats does SELECT ... FOR UPDATE
src/main/resources/db/migration/   Flyway SQL: V1 schema, V2 demo data
```

How concurrency is handled: `ReservationService.reserve` runs in one transaction and locks the requested
seat rows (`SELECT ... FOR NO KEY UPDATE`, ordered by id). Concurrent requests for the same seat wait for
the lock, then see the seat as RESERVED and get 409. A partial unique index on `reservation_seats(seat_id) WHERE active`
is a second safety net in the database itself.
