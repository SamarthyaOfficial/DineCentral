-- Flyway migration #1. Files are named V<version>__<description>.sql and run once, in order.
-- NEVER edit a migration after it has run anywhere: add a new V2__... instead.
CREATE TABLE greetings (
    id      BIGSERIAL PRIMARY KEY,
    message VARCHAR(255) NOT NULL
);

INSERT INTO greetings (message) VALUES ('Hello from PostgreSQL via Spring Boot! 🍽️');
