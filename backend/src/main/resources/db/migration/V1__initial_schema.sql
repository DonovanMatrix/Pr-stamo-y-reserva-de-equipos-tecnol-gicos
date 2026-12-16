CREATE TABLE equipment_unit (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    type VARCHAR(100) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    operational_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE reservation (
    id UUID PRIMARY KEY,
    unit_id UUID NOT NULL REFERENCES equipment_unit(id),
    requester_id UUID NOT NULL,
    period_start TIMESTAMPTZ NOT NULL,
    period_end TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL DEFAULT '',
    status VARCHAR(32) NOT NULL,
    approved_at TIMESTAMPTZ,
    rejected_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    returned_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT reservation_period_valid CHECK (period_start < period_end)
);

CREATE EXTENSION IF NOT EXISTS btree_gist;
ALTER TABLE reservation ADD CONSTRAINT reservation_no_active_overlap
    EXCLUDE USING gist (
        unit_id WITH =,
        tstzrange(period_start, period_end, '[)') WITH &&
    ) WHERE (status IN ('APPROVED', 'DELIVERED'));

CREATE INDEX reservation_unit_period_idx ON reservation(unit_id, period_start, period_end);
CREATE INDEX reservation_requester_status_idx ON reservation(requester_id, status);

CREATE TABLE reservation_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id UUID NOT NULL REFERENCES reservation(id),
    event VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    actor_id UUID,
    details TEXT NOT NULL DEFAULT ''
);

CREATE INDEX reservation_history_reservation_idx ON reservation_history(reservation_id, occurred_at);

INSERT INTO equipment_unit (id, name, type, description, active, operational_status) VALUES
('10000000-0000-4000-8000-000000000001', 'Laptop Dell Latitude', 'Computación', 'Equipo de demostración para prácticas.', TRUE, 'ACTIVE'),
('10000000-0000-4000-8000-000000000002', 'Proyector Epson', 'Proyección', 'Equipo de demostración para presentaciones.', TRUE, 'ACTIVE'),
('10000000-0000-4000-8000-000000000003', 'Cámara Canon EOS', 'Multimedia', 'Equipo de demostración para laboratorio.', TRUE, 'ACTIVE');
