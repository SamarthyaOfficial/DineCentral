-- Phase 5: employee profiles, time clock and planned shifts.

ALTER TABLE users ADD COLUMN phone     VARCHAR(30);
ALTER TABLE users ADD COLUMN job_title VARCHAR(80);
ALTER TABLE users ADD COLUMN hired_on  DATE;
-- Deactivated employees (left the company) keep their history but can no longer log in.
ALTER TABLE users ADD COLUMN active    BOOLEAN NOT NULL DEFAULT TRUE;

-- One row per work session. clock_out stays NULL while the person is clocked in.
CREATE TABLE attendance (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id),
    branch_id  BIGINT      NOT NULL REFERENCES branches (id),
    clock_in   TIMESTAMPTZ NOT NULL,
    clock_out  TIMESTAMPTZ,
    CHECK (clock_out IS NULL OR clock_out > clock_in)
);

-- The DATABASE guarantees nobody can be clocked in twice: at most ONE open session per person.
-- (Two quick taps, or two devices, cannot both win; the second insert is refused.)
CREATE UNIQUE INDEX uq_attendance_one_open_session ON attendance (user_id) WHERE clock_out IS NULL;
CREATE INDEX idx_attendance_branch_clock_in ON attendance (branch_id, clock_in DESC);
CREATE INDEX idx_attendance_user_clock_in   ON attendance (user_id, clock_in DESC);

-- Planned shifts, set by managers.
CREATE TABLE shifts (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users (id),
    branch_id   BIGINT      NOT NULL REFERENCES branches (id),
    starts_at   TIMESTAMPTZ NOT NULL,
    ends_at     TIMESTAMPTZ NOT NULL,
    note        VARCHAR(200),
    created_by  BIGINT      NOT NULL REFERENCES users (id),
    CHECK (ends_at > starts_at)
);
CREATE INDEX idx_shifts_user_start   ON shifts (user_id, starts_at);
CREATE INDEX idx_shifts_branch_start ON shifts (branch_id, starts_at);
