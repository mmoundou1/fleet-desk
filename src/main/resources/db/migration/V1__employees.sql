-- Employees and their roles (SRS 3.18, 3.19; ADR-007). No password or other credential is
-- stored (CON-4). Employees are deactivated, never deleted (Auth.Roles-5).

CREATE TABLE employee (
    employee_id      uuid        PRIMARY KEY,
    email            text        NOT NULL UNIQUE,
    display_name     text        NOT NULL,
    provider_subject text        UNIQUE,            -- set at the first sign-in
    status           text        NOT NULL DEFAULT 'active',
    created_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT employee_email_lower  CHECK (email = lower(email)),
    CONSTRAINT employee_status_known CHECK (status IN ('active', 'deactivated'))
);

CREATE TABLE employee_role (
    employee_id uuid NOT NULL REFERENCES employee,
    role        text NOT NULL,
    PRIMARY KEY (employee_id, role),
    CONSTRAINT employee_role_known CHECK (role IN
        ('rental_agent', 'fleet_manager', 'branch_manager', 'accountant', 'system_administrator'))
);
