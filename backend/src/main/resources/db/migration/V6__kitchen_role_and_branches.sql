-- Phase 2.5: a fourth role (KITCHEN) and employees that belong to a branch.

ALTER TABLE users DROP CONSTRAINT users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IN ('CUSTOMER', 'KITCHEN', 'STAFF', 'MANAGER'));

-- Which branch an employee works at. NULL for customers, and for managers who oversee every branch.
ALTER TABLE users ADD COLUMN branch_id BIGINT REFERENCES branches (id);

-- Existing databases may already contain STAFF users from before branches existed (Phase 2 demo
-- data). Give them a branch BEFORE the rule below, or adding the rule would fail on those rows.
UPDATE users
SET branch_id = (SELECT id FROM branches ORDER BY name LIMIT 1)
WHERE role IN ('KITCHEN', 'STAFF') AND branch_id IS NULL;

-- A database-level safety net: kitchen and counter staff MUST have a branch.
ALTER TABLE users ADD CONSTRAINT users_employee_has_branch
    CHECK (role NOT IN ('KITCHEN', 'STAFF') OR branch_id IS NOT NULL);
