-- Runs before every integration test: removes reservations and frees all seats,
-- so each test starts from the same clean demo data.
DELETE FROM reservation_seats;
DELETE FROM reservations;
UPDATE seats SET status = 'AVAILABLE';
-- Settings back to the values from V4__tenant_settings.sql.
UPDATE tenant_settings SET max_seats_per_reservation = 4 WHERE tenant_id = 'tenant-a';
UPDATE tenant_settings SET max_seats_per_reservation = 2 WHERE tenant_id = 'tenant-b';
