-- What registering a vehicle needs (Fleet.Profile-1, -2) beyond the vehicle table itself.

-- Release 1.0 has one branch (CON-7). Its real name is open (TBD-15).
INSERT INTO branch (branch_id, name) VALUES (gen_random_uuid(), 'Pilot branch');

-- "abc-1234" and "ABC-1234" are the same plate, so only one spelling may be stored.
-- Without this, the unique rules on these columns could be walked around.
ALTER TABLE vehicle
    ADD CONSTRAINT vehicle_fleet_number_upper CHECK (fleet_number = upper(fleet_number)),
    ADD CONSTRAINT vehicle_registration_upper CHECK (registration_number = upper(registration_number));

-- Who did what, and when (Audit.Trail-1). Rows are only ever added (Audit.Trail-2).
CREATE TABLE audit_entry (
    audit_entry_id uuid        PRIMARY KEY,
    employee_id    uuid        NOT NULL REFERENCES employee,
    occurred_at    timestamptz NOT NULL DEFAULT now(),
    action         text        NOT NULL,    -- such as vehicle_registered
    record_id      uuid        NOT NULL     -- the vehicle, reservation, ... it was done to
);

CREATE INDEX audit_entry_by_record ON audit_entry (record_id, occurred_at);
