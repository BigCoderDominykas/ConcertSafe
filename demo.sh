#!/usr/bin/env bash
# Runs the demo scenario from the design document (section 7) against the running app.
# Start the app first with ./mvnw spring-boot:run, then in another terminal: ./demo.sh
set -u

API=http://localhost:8080
RESULTS=$(mktemp)

# Sends one reservation request and appends the HTTP status code to $RESULTS.
reserve() { # tenant customer seats-json
  curl -s -o /dev/null -w "%{http_code}\n" -X POST "$API/reservations" \
    -H "X-Tenant-Id: $1" -H "Content-Type: application/json" \
    -d "{\"concertId\":\"concert-101\",\"customerId\":\"$2\",\"seatIds\":$3}" >> "$RESULTS"
}

summary() { # prints e.g. "201 x1, 409 x99" and clears the results file
  sort "$RESULTS" | uniq -c | awk '{printf "%s x%s  ", $2, $1}'; echo
  : > "$RESULTS"
}

seats() {
  curl -s -H "X-Tenant-Id: tenant-a" "$API/concerts/concert-101/seats"; echo
}

echo "0. Reset demo data (all seats free, no reservations)"
if command -v docker-compose >/dev/null; then COMPOSE="docker-compose"; else COMPOSE="docker compose"; fi
$COMPOSE exec -T postgres psql -q -U concertsafe -d concertsafe < src/test/resources/reset-data.sql

echo; echo "1. Seat list of concert-101 (tenant-a)"
seats

echo; echo "2. customer-25 reserves [A1, A2]   expected: 201 x1"
reserve tenant-a customer-25 '["A1","A2"]'
summary

echo; echo "3. 100 customers reserve [A3] at the same time   expected: 201 x1, 409 x99"
for i in $(seq 1 100); do reserve tenant-a "customer-$i" '["A3"]' & done; wait
summary

echo; echo "4. 50 x [A4, A5] and 50 x [A5, A6] at the same time   expected: 201 x1, 409 x99"
for i in $(seq 1 50); do
  reserve tenant-a "customer-$i" '["A4","A5"]' &
  reserve tenant-a "customer-$((i + 50))" '["A5","A6"]' &
done; wait
summary

echo; echo "5. customer-30 reserves [A7] and customer-31 reserves [A8] at the same time   expected: 201 x2"
reserve tenant-a customer-30 '["A7"]' &
reserve tenant-a customer-31 '["A8"]' &
wait
summary

echo; echo "6. customer-40 reserves [A9, A10, A11] (A11 does not exist)   expected: 404 x1"
curl -s -X POST "$API/reservations" -H "X-Tenant-Id: tenant-a" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","customerId":"customer-40","seatIds":["A9","A10","A11"]}'; echo

echo; echo "7. tenant-b tries to reserve A9 of tenant-a's concert-101   expected: 404 x1"
curl -s -X POST "$API/reservations" -H "X-Tenant-Id: tenant-b" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","customerId":"customer-50","seatIds":["A9"]}'; echo

echo; echo "Final seat list   expected: 7 RESERVED (A1 A2 A3 A5 A7 A8 + A4 or A6), 3 AVAILABLE"
seats

echo; echo "Active reservations per seat (must never be more than 1):"
$COMPOSE exec -T postgres psql -q -U concertsafe -d concertsafe -c \
  "SELECT s.label, count(*) AS active_reservations FROM reservation_seats rs JOIN seats s ON s.id = rs.seat_id
   WHERE rs.active GROUP BY s.id, s.label ORDER BY s.id;"

rm -f "$RESULTS"
