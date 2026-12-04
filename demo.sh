#!/usr/bin/env bash
# Runs the demo scenario from the design document (section 7) against the running system.
# Start the system first (see README), then in another terminal: ./demo.sh
set -u

API=${API:-http://localhost:8080}
PASSWORD=demo123
WORK=$(mktemp -d)
RESULTS="$WORK/results"

# Logs in and prints the JWT token of the given user.
login() { # username
  curl -s -X POST "$API/auth/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$1\",\"password\":\"$PASSWORD\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/'
}

# Sends one reservation request with a token and appends the HTTP status code to $RESULTS.
reserve() { # token seats-json
  curl -s -o /dev/null -w "%{http_code}\n" -X POST "$API/reservations" \
    -H "Authorization: Bearer $1" -H "Content-Type: application/json" \
    -d "{\"concertId\":\"concert-101\",\"seatIds\":$2}" >> "$RESULTS"
}

summary() { # prints e.g. "201 x1  409 x99" and clears the results file
  sort "$RESULTS" | uniq -c | awk '{printf "%s x%s  ", $2, $1}'; echo
  : > "$RESULTS"
}

seats() { # token
  curl -s -H "Authorization: Bearer $1" "$API/concerts/concert-101/seats"; echo
}

echo "0. Reset demo data (all seats free, no reservations)"
if command -v docker-compose >/dev/null; then COMPOSE="docker-compose"; else COMPOSE="docker compose"; fi
$COMPOSE exec -T postgres psql -q -U concertsafe -d concertsafe < src/test/resources/reset-data.sql \
  || { echo "Reset failed: is the system running (docker compose up) and does the .env file exist?"; exit 1; }

echo "   Logging in customer-1 .. customer-100 (tenant-a) and customer-b1 (tenant-b)..."
for i in $(seq 1 100); do login "customer-$i" > "$WORK/token-$i" & done; wait
TOKEN_B=$(login customer-b1)
token() { cat "$WORK/token-$1"; }

echo; echo "1. Seat list of concert-101 (as customer-1 of tenant-a)"
seats "$(token 1)"

echo; echo "2. customer-25 reserves [A1, A2]   expected: 201 x1"
reserve "$(token 25)" '["A1","A2"]'
summary

echo; echo "3. 100 customers reserve [A3] at the same time   expected: 201 x1, 409 x99"
for i in $(seq 1 100); do reserve "$(token "$i")" '["A3"]' & done; wait
summary

echo; echo "4. 50 x [A4, A5] and 50 x [A5, A6] at the same time   expected: 201 x1, 409 x99"
for i in $(seq 1 50); do
  reserve "$(token "$i")" '["A4","A5"]' &
  reserve "$(token $((i + 50)))" '["A5","A6"]' &
done; wait
summary

echo; echo "5. customer-30 reserves [A7] and customer-31 reserves [A8] at the same time   expected: 201 x2"
reserve "$(token 30)" '["A7"]' &
reserve "$(token 31)" '["A8"]' &
wait
summary

echo; echo "6. customer-40 reserves [A9, A10, A11] (A11 does not exist)   expected: 404"
curl -s -X POST "$API/reservations" -H "Authorization: Bearer $(token 40)" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","seatIds":["A9","A10","A11"]}'; echo

echo; echo "7. customer-b1 (tenant-b) tries to reserve A9 of tenant-a's concert-101   expected: 404"
curl -s -X POST "$API/reservations" -H "Authorization: Bearer $TOKEN_B" -H "Content-Type: application/json" \
  -d '{"concertId":"concert-101","seatIds":["A9"]}'; echo

echo; echo "Final seat list   expected: 7 RESERVED (A1 A2 A3 A5 A7 A8 + A4 or A6), 3 AVAILABLE"
seats "$(token 1)"

echo; echo "Active reservations per seat (must never be more than 1):"
$COMPOSE exec -T postgres psql -q -U concertsafe -d concertsafe -c \
  "SELECT s.label, count(*) AS active_reservations FROM reservation_seats rs JOIN seats s ON s.id = rs.seat_id
   WHERE rs.active GROUP BY s.id, s.label ORDER BY s.id;"

rm -rf "$WORK"
