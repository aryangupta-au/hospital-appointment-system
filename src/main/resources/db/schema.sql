-- Hospital Appointment System — PostgreSQL schema
-- Requires PostgreSQL 14+. The btree_gist extension enables the
-- exclusion constraint that prevents overlapping appointments per doctor.

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE IF NOT EXISTS departments (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS doctors (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(160) NOT NULL,
    department_id   BIGINT NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    specialisation  VARCHAR(160) NOT NULL,
    email           VARCHAR(254) NOT NULL UNIQUE,
    phone           VARCHAR(32)  NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS patients (
    id            BIGSERIAL PRIMARY KEY,
    first_name    VARCHAR(80) NOT NULL,
    last_name     VARCHAR(80) NOT NULL,
    email         VARCHAR(254) NOT NULL UNIQUE,
    phone         VARCHAR(32) NOT NULL,
    date_of_birth DATE NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT patients_dob_in_past CHECK (date_of_birth < CURRENT_DATE)
);

CREATE TABLE IF NOT EXISTS appointments (
    id          BIGSERIAL PRIMARY KEY,
    doctor_id   BIGINT NOT NULL REFERENCES doctors(id) ON DELETE RESTRICT,
    patient_id  BIGINT NOT NULL REFERENCES patients(id) ON DELETE RESTRICT,
    starts_at   TIMESTAMPTZ NOT NULL,
    ends_at     TIMESTAMPTZ NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
                CHECK (status IN ('SCHEDULED','CANCELLED','COMPLETED','NO_SHOW')),
    reason      VARCHAR(500) NOT NULL,
    notes       VARCHAR(1000),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT appointments_time_order CHECK (ends_at > starts_at),
    CONSTRAINT appointments_max_duration CHECK (ends_at - starts_at <= INTERVAL '4 hours'),
    -- No two SCHEDULED appointments for the same doctor may overlap.
    -- '[)' means back-to-back appointments (one ends as the next starts) are allowed.
    CONSTRAINT appointments_no_doctor_overlap
        EXCLUDE USING gist (
            doctor_id WITH =,
            tstzrange(starts_at, ends_at, '[)') WITH &&
        ) WHERE (status = 'SCHEDULED'),
    CONSTRAINT appointments_no_patient_overlap
        EXCLUDE USING gist (
            patient_id WITH =,
            tstzrange(starts_at, ends_at, '[)') WITH &&
        ) WHERE (status = 'SCHEDULED')
);

CREATE TABLE IF NOT EXISTS waiting_list (
    id               BIGSERIAL PRIMARY KEY,
    patient_id       BIGINT NOT NULL REFERENCES patients(id) ON DELETE CASCADE,
    doctor_id        BIGINT REFERENCES doctors(id) ON DELETE CASCADE,
    department_id    BIGINT REFERENCES departments(id) ON DELETE CASCADE,
    preferred_start  TIMESTAMPTZ NOT NULL,
    preferred_end    TIMESTAMPTZ NOT NULL,
    priority         INTEGER NOT NULL DEFAULT 0 CHECK (priority BETWEEN 0 AND 10),
    status           VARCHAR(20) NOT NULL DEFAULT 'WAITING'
                     CHECK (status IN ('WAITING','OFFERED','BOOKED','EXPIRED','CANCELLED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT waiting_list_time_order CHECK (preferred_end > preferred_start),
    CONSTRAINT waiting_list_target CHECK (doctor_id IS NOT NULL OR department_id IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_doctors_department ON doctors(department_id) WHERE active;
CREATE INDEX IF NOT EXISTS idx_doctors_specialisation ON doctors(lower(specialisation));
CREATE INDEX IF NOT EXISTS idx_patients_last_name ON patients(lower(last_name));
CREATE INDEX IF NOT EXISTS idx_appointments_doctor_time ON appointments(doctor_id, starts_at);
CREATE INDEX IF NOT EXISTS idx_appointments_patient_time ON appointments(patient_id, starts_at);
CREATE INDEX IF NOT EXISTS idx_appointments_status_time ON appointments(status, starts_at);
CREATE INDEX IF NOT EXISTS idx_waiting_list_queue ON waiting_list(status, priority DESC, created_at);
