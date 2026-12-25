-- "Sign in with Google": remember which Google account a customer is (Google's permanent id for them).
ALTER TABLE users ADD COLUMN google_sub VARCHAR(64) UNIQUE;
