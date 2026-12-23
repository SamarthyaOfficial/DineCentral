-- Menu schema. Money is NUMERIC(10,2): exact decimal, never floating point.

CREATE TABLE branches (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone   VARCHAR(30)
);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    slug        VARCHAR(50)  NOT NULL UNIQUE,   -- URL-friendly id: /category/pizza
    name        VARCHAR(100) NOT NULL,
    emoji       VARCHAR(10)  NOT NULL,
    sort_order  INT          NOT NULL DEFAULT 0
);

CREATE TABLE menu_items (
    id           BIGSERIAL PRIMARY KEY,
    category_id  BIGINT        NOT NULL REFERENCES categories (id),  -- FOREIGN KEY
    name         VARCHAR(120)  NOT NULL,
    description  VARCHAR(500)  NOT NULL,
    price        NUMERIC(10,2) NOT NULL CHECK (price >= 0),         -- DB-level safety net
    vegetarian   BOOLEAN       NOT NULL DEFAULT FALSE,
    available    BOOLEAN       NOT NULL DEFAULT TRUE
);

-- Index: lets Postgres find all items of a category without scanning the whole table.
CREATE INDEX idx_menu_items_category ON menu_items (category_id);
