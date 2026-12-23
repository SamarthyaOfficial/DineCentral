-- Orders and their lines.
-- order_items SNAPSHOTS the item name and unit price at purchase time: if the menu price
-- changes tomorrow, yesterday's order (and its total) must not change.

CREATE TABLE orders (
    id                 BIGSERIAL PRIMARY KEY,
    user_id            BIGINT        NOT NULL REFERENCES users (id),
    branch_id          BIGINT        NOT NULL REFERENCES branches (id),
    status             VARCHAR(20)   NOT NULL
        CHECK (status IN ('PENDING_PAYMENT','PAID','PREPARING','READY','COMPLETED','CANCELLED')),
    total              NUMERIC(10,2) NOT NULL CHECK (total >= 0),
    payment_reference  VARCHAR(255) UNIQUE,   -- Stripe session id (or mock id); UNIQUE blocks reuse
    version            BIGINT        NOT NULL DEFAULT 0,  -- optimistic locking (see Order entity)
    created_at         TIMESTAMPTZ   NOT NULL,
    paid_at            TIMESTAMPTZ
);

CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_status ON orders (status);   -- the kitchen screen will filter by status

CREATE TABLE order_items (
    id            BIGSERIAL PRIMARY KEY,
    order_id      BIGINT        NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    menu_item_id  BIGINT        NOT NULL REFERENCES menu_items (id),
    item_name     VARCHAR(120)  NOT NULL,           -- snapshot
    unit_price    NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0),   -- snapshot
    quantity      INT           NOT NULL CHECK (quantity BETWEEN 1 AND 20)
);

CREATE INDEX idx_order_items_order ON order_items (order_id);
