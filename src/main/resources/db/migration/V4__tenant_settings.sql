-- Per-tenant configuration. Each organizer decides its own reservation rules.

CREATE TABLE tenant_settings (
    tenant_id                 VARCHAR(50) PRIMARY KEY REFERENCES tenants (id),
    max_seats_per_reservation INTEGER     NOT NULL CHECK (max_seats_per_reservation BETWEEN 1 AND 10)
);

INSERT INTO tenant_settings (tenant_id, max_seats_per_reservation) VALUES
    ('tenant-a', 4),
    ('tenant-b', 2);
