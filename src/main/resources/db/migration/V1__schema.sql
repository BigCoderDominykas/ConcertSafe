-- ConcertSafe schema. Every tenant-owned table carries tenant_id so all queries can be scoped to one tenant.

CREATE TABLE tenants (
    id   VARCHAR(50)  PRIMARY KEY,
    name VARCHAR(200) NOT NULL
);

CREATE TABLE concerts (
    id        VARCHAR(50)  PRIMARY KEY,
    tenant_id VARCHAR(50)  NOT NULL REFERENCES tenants (id),
    name      VARCHAR(200) NOT NULL,
    starts_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_concerts_tenant ON concerts (tenant_id);

CREATE TABLE seats (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id  VARCHAR(50) NOT NULL REFERENCES tenants (id),
    concert_id VARCHAR(50) NOT NULL REFERENCES concerts (id),
    label      VARCHAR(10) NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
        CHECK (status IN ('AVAILABLE', 'RESERVED')),
    CONSTRAINT uq_seat_label_per_concert UNIQUE (concert_id, label)
);

CREATE INDEX idx_seats_tenant_concert ON seats (tenant_id, concert_id);

CREATE TABLE reservations (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id   VARCHAR(50) NOT NULL REFERENCES tenants (id),
    concert_id  VARCHAR(50) NOT NULL REFERENCES concerts (id),
    customer_id VARCHAR(50) NOT NULL,
    status      VARCHAR(20) NOT NULL
        CHECK (status IN ('RESERVED', 'CANCELLED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_reservations_tenant ON reservations (tenant_id);

CREATE TABLE reservation_seats (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id BIGINT  NOT NULL REFERENCES reservations (id),
    seat_id        BIGINT  NOT NULL REFERENCES seats (id),
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_seat_once_per_reservation UNIQUE (reservation_id, seat_id)
);

-- Safety net under the row-locking logic: the database itself refuses a second active reservation for a seat.
CREATE UNIQUE INDEX uq_one_active_reservation_per_seat
    ON reservation_seats (seat_id) WHERE active;
