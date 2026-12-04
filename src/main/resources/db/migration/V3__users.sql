-- Users who can log in. Each user belongs to exactly one tenant and has one role.
-- ADMIN    = organizer staff (manages the tenant's settings and reservations)
-- CUSTOMER = buys tickets (reserves and cancels own reservations)

CREATE TABLE users (
    username      VARCHAR(50)  PRIMARY KEY,
    tenant_id     VARCHAR(50)  NOT NULL REFERENCES tenants (id),
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'CUSTOMER'))
);

-- Demo users. All of them have the password "demo123" (only its BCrypt hash is stored).
INSERT INTO users (username, tenant_id, password_hash, role) VALUES
    ('admin-a', 'tenant-a', '$2a$10$FEDNmsd/cGvcYvA9ZIX7e./KefcmuQIHDslwZ2n1blSveRljG.iAO', 'ADMIN'),
    ('admin-b', 'tenant-b', '$2a$10$FEDNmsd/cGvcYvA9ZIX7e./KefcmuQIHDslwZ2n1blSveRljG.iAO', 'ADMIN');

-- tenant-a customers: customer-1 .. customer-100 (100 users for the concurrency demo)
INSERT INTO users (username, tenant_id, password_hash, role)
SELECT 'customer-' || n, 'tenant-a', '$2a$10$FEDNmsd/cGvcYvA9ZIX7e./KefcmuQIHDslwZ2n1blSveRljG.iAO', 'CUSTOMER'
FROM generate_series(1, 100) AS n;

-- tenant-b customers: customer-b1 .. customer-b5
INSERT INTO users (username, tenant_id, password_hash, role)
SELECT 'customer-b' || n, 'tenant-b', '$2a$10$FEDNmsd/cGvcYvA9ZIX7e./KefcmuQIHDslwZ2n1blSveRljG.iAO', 'CUSTOMER'
FROM generate_series(1, 5) AS n;
