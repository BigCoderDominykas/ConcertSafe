-- Demo data from the stage I design document (section 7).

INSERT INTO tenants (id, name) VALUES
    ('tenant-a', 'Organizer A'),
    ('tenant-b', 'Organizer B');

INSERT INTO concerts (id, tenant_id, name, starts_at) VALUES
    ('concert-101', 'tenant-a', 'Concert 101', '2026-12-12 19:00:00+02'),
    ('concert-201', 'tenant-b', 'Concert 201', '2026-12-19 20:00:00+02');

-- concert-101: seats A1..A10
INSERT INTO seats (tenant_id, concert_id, label)
SELECT 'tenant-a', 'concert-101', 'A' || n FROM generate_series(1, 10) AS n;

-- concert-201: seats B1..B5
INSERT INTO seats (tenant_id, concert_id, label)
SELECT 'tenant-b', 'concert-201', 'B' || n FROM generate_series(1, 5) AS n;
