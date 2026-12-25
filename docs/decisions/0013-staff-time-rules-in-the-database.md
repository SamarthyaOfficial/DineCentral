# 0013: Staff time clock, with the important rules enforced by the database

**Status:** accepted and built (Phase 5)

**Decision:**
- A work session is a row in `attendance` (clock_in, clock_out NULL while open). A **partial unique index** ("one row per person where clock_out IS NULL") means the database itself refuses a second open session, so double taps, two devices or a race can never create one. The application checks first for a friendly message; the index is the guarantee. The leftover violation maps to HTTP 409.
- Employees (KITCHEN, STAFF) must have a branch (a CHECK constraint). Managers have none and oversee all.
- Managers create employee accounts (they cannot create managers or customers there) and deactivate rather than delete: history stays, login stops, an open session is closed.
- Shifts reject zero-length ranges (CHECK) and overlaps for the same person (checked in the service).
- Times are stored in UTC; "a day" in reports is a UTC day.

**Why:** application checks can be bypassed by concurrency or by a future bug; constraints in the database cannot. Tests include six simultaneous clock-ins that must produce exactly one session.

**Trade-offs / limits:**
- UTC days: a restaurant in another time zone would see its "day" split at the wrong hour; real use needs a per-branch time zone.
- The manager sets the first password and tells the employee. A real product would email an invite link and force a password change.
- A deactivated employee's existing login token works until it expires (up to 60 minutes) because tokens are not checked against the database (see decision 0007).
- No overtime, breaks or payroll rules; just sessions and planned shifts.
