-- Users. We store a BCrypt HASH of the password, never the password itself.
CREATE TABLE users (
    id             BIGSERIAL PRIMARY KEY,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('CUSTOMER', 'STAFF', 'MANAGER')),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Case-insensitive uniqueness: "Ann@x.com" and "ann@x.com" are the same account.
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
