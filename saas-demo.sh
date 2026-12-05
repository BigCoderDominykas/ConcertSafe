#!/usr/bin/env bash
# Stage III demo: login, tenant isolation, roles, per-tenant setting and a stateless API.
# Start the system first (docker compose up), then in another terminal: ./saas-demo.sh
set -u

API=${API:-http://localhost:8080}
if command -v docker-compose >/dev/null; then COMPOSE="docker-compose"; else COMPOSE="docker compose"; fi

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

step() { echo; echo "=== $*"; }

login() { # username -> token
  curl -s -X POST "$API/auth/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$1\",\"password\":\"demo123\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/'
}

call() { # token method path [json-body] -> prints "HTTP <code>  <body>"
  local code
  if [ -n "${4:-}" ]; then
    code=$(curl -s -o "$WORK/body" -w "%{http_code}" -X "$2" "$API$3" -H "Authorization: Bearer $1" \
      -H "Content-Type: application/json" -d "$4")
  else
    code=$(curl -s -o "$WORK/body" -w "%{http_code}" -X "$2" "$API$3" -H "Authorization: Bearer $1")
  fi
  echo "   HTTP $code  $(cat "$WORK/body")"
}

reserve_id() { # token seats-json concert -> prints the new reservation id
  curl -s -X POST "$API/reservations" -H "Authorization: Bearer $1" -H "Content-Type: application/json" \
    -d "{\"concertId\":\"$3\",\"seatIds\":$2}" | sed -E 's/.*"reservationId":([0-9]+).*/\1/'
}

step "0. Reset demo data (seats free, no reservations, settings: tenant-a 4, tenant-b 2)"
$COMPOSE exec -T postgres psql -q -U concertsafe -d concertsafe < src/test/resources/reset-data.sql \
  || { echo "Reset failed: is the system running (docker compose up) and does the .env file exist?"; exit 1; }

step "1. Login - the token says who you are, which tenant you belong to and your role"
curl -s -X POST "$API/auth/login" -H "Content-Type: application/json" \
  -d '{"username":"admin-a","password":"demo123"}' | sed -E 's/"token":"([^"]{20})[^"]*"/"token":"\1..."/'; echo
echo "   wrong password:"
curl -s -X POST "$API/auth/login" -H "Content-Type: application/json" -d '{"username":"admin-a","password":"x"}'; echo
ADMIN_A=$(login admin-a); CUSTOMER_A=$(login customer-1); CUSTOMER_A2=$(login customer-2)
ADMIN_B=$(login admin-b); CUSTOMER_B=$(login customer-b1)
echo "   no token at all:"
curl -s "$API/concerts/concert-101/seats"; echo

step "2. Tenant isolation - tenant-b users put tenant-a ids into their requests"
RES_A=$(reserve_id "$CUSTOMER_A" '["A1"]' concert-101)
echo "   customer-1 (tenant-a) reserved A1 -> reservation $RES_A"
echo "   customer-b1 reads concert-101 seats:";           call "$CUSTOMER_B" GET /concerts/concert-101/seats
echo "   customer-b1 reserves A9 of concert-101:";        call "$CUSTOMER_B" POST /reservations '{"concertId":"concert-101","seatIds":["A9"]}'
echo "   admin-b cancels tenant-a reservation $RES_A:";    call "$ADMIN_B" DELETE "/reservations/$RES_A"
echo "   admin-b lists reservations (sees only tenant-b):"; call "$ADMIN_B" GET /reservations

step "3. Roles - the same action allowed for ADMIN, refused for CUSTOMER"
echo "   customer-1 lists all reservations:";        call "$CUSTOMER_A" GET /reservations
echo "   admin-a lists all reservations:";           call "$ADMIN_A" GET /reservations
echo "   customer-2 cancels customer-1's reservation:"; call "$CUSTOMER_A2" DELETE "/reservations/$RES_A"
echo "   customer-1 changes the settings:";          call "$CUSTOMER_A" PUT /settings '{"maxSeatsPerReservation":10}'

step "4. Tenant setting - max seats per reservation (tenant-a: 4, tenant-b: 2)"
echo "   customer-1 (tenant-a) reserves 3 seats:";   call "$CUSTOMER_A" POST /reservations '{"concertId":"concert-101","seatIds":["A2","A3","A4"]}'
echo "   customer-b1 (tenant-b) reserves 3 seats:";  call "$CUSTOMER_B" POST /reservations '{"concertId":"concert-201","seatIds":["B1","B2","B3"]}'
echo "   admin-a changes tenant-a's limit to 2:";     call "$ADMIN_A" PUT /settings '{"maxSeatsPerReservation":2}'
echo "   customer-2 (tenant-a) reserves 3 seats now:"; call "$CUSTOMER_A2" POST /reservations '{"concertId":"concert-101","seatIds":["A5","A6","A7"]}'
echo "   tenant-b settings are unchanged:";          call "$ADMIN_B" GET /settings
echo "   customer-b1 (tenant-b) reserves 2 seats:";  call "$CUSTOMER_B" POST /reservations '{"concertId":"concert-201","seatIds":["B1","B2"]}'

step "5. Stateless API - restart the app container, the same token still works"
$COMPOSE restart app > /dev/null 2>&1
printf "   waiting for the app"; until curl -s -o /dev/null "$API/settings"; do printf "."; sleep 1; done; echo
echo "   admin-a's token from before the restart:"; call "$ADMIN_A" GET /settings

echo; echo "Done. Run ./demo.sh for the concurrency scenario, ./quality-test.sh for the quality attribute experiment."
