-- The core of Fleet Desk: vehicles, customers, reservations, and the rule that a vehicle is
-- never promised twice for the same moment (INT-1, ADR-003).
-- Prices, rentals, invoices and payments arrive with the features that need them.

-- Lets one constraint compare a uuid for equality and a period for overlap.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- One row in Release 1.0, so that later releases can add branches (CON-7).
CREATE TABLE branch (
    branch_id uuid PRIMARY KEY,
    name      text NOT NULL UNIQUE
);

CREATE TABLE vehicle (
    vehicle_id          uuid    PRIMARY KEY,
    branch_id           uuid    NOT NULL REFERENCES branch,
    fleet_number        text    NOT NULL UNIQUE,    -- "Fleet ID" on screen, such as VEH-0042
    registration_number text    NOT NULL,
    make                text    NOT NULL,
    model               text    NOT NULL,
    model_year          integer NOT NULL,
    category            text    NOT NULL,
    seats               integer NOT NULL,
    daily_rate_cents    integer NOT NULL,           -- whole cents (CON-3)
    mileage             integer NOT NULL,
    fuel_quarters       integer NOT NULL,           -- quarters of a tank
    status              text    NOT NULL DEFAULT 'in_service',
    readiness           text    NOT NULL DEFAULT 'ready',
    -- "On rent" and "available" are deliberately absent: they are derived (ADR-004).
    CONSTRAINT vehicle_category_known CHECK (category IN
        ('economy_car', 'sedan', 'suv', 'pickup_truck', 'passenger_van', 'cargo_van')),
    CONSTRAINT vehicle_seats_positive  CHECK (seats > 0),
    CONSTRAINT vehicle_rate_positive   CHECK (daily_rate_cents > 0),
    CONSTRAINT vehicle_mileage_valid   CHECK (mileage >= 0),
    CONSTRAINT vehicle_fuel_valid      CHECK (fuel_quarters BETWEEN 0 AND 4),
    CONSTRAINT vehicle_status_known    CHECK (status IN ('in_service', 'withdrawn', 'retired')),
    CONSTRAINT vehicle_readiness_known CHECK (readiness IN ('ready', 'needs_preparation'))
);

-- Fleet.Profile-2: a retired vehicle's registration number may be used again.
CREATE UNIQUE INDEX vehicle_registration_in_use
    ON vehicle (registration_number) WHERE status <> 'retired';

CREATE TABLE customer (
    customer_id        uuid        PRIMARY KEY,
    full_name          text        NOT NULL,
    business_name      text,
    telephone          text        NOT NULL,
    email              text        NOT NULL,
    license_number     text        NOT NULL UNIQUE,  -- Customer.Record-4
    license_expires_on date        NOT NULL,
    created_at         timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE reservation (
    reservation_id      uuid        PRIMARY KEY,
    confirmation_number text        NOT NULL UNIQUE,
    customer_id         uuid        NOT NULL REFERENCES customer,
    vehicle_id          uuid        NOT NULL REFERENCES vehicle,  -- the vehicle promised; a swap never changes it
    pickup_at           timestamptz NOT NULL,
    return_at           timestamptz NOT NULL,
    status              text        NOT NULL DEFAULT 'confirmed',
    created_by          uuid        NOT NULL REFERENCES employee,
    created_at          timestamptz NOT NULL DEFAULT now(),
    submission_key      uuid        NOT NULL,                     -- one per form shown (Reservation.Create-6)
    CONSTRAINT reservation_period_valid     CHECK (return_at > pickup_at),
    CONSTRAINT reservation_status_known     CHECK (status IN ('confirmed', 'fulfilled', 'cancelled', 'no_show')),
    CONSTRAINT reservation_submitted_once   UNIQUE (created_by, submission_key)
);

-- The occupation of one vehicle for one period, preparation time included.
CREATE TABLE allocation (
    allocation_id  uuid      PRIMARY KEY,
    vehicle_id     uuid      NOT NULL REFERENCES vehicle,
    reservation_id uuid      NOT NULL REFERENCES reservation,
    period         tstzrange NOT NULL,
    active         boolean   NOT NULL DEFAULT true,
    -- Start included, end excluded: one may begin at the moment another finishes.
    CONSTRAINT allocation_period_valid CHECK (
        NOT isempty(period) AND lower(period) IS NOT NULL AND upper(period) IS NOT NULL
        AND lower_inc(period) AND NOT upper_inc(period)),
    CONSTRAINT allocation_no_overlap EXCLUDE USING gist (vehicle_id WITH =, period WITH &&) WHERE (active)
);

CREATE UNIQUE INDEX allocation_one_active_per_reservation
    ON allocation (reservation_id) WHERE active;
