-- Runs before every integration test: removes reservations and frees all seats,
-- so each test starts from the same clean demo data.
DELETE FROM reservation_seats;
DELETE FROM reservations;
UPDATE seats SET status = 'AVAILABLE';
