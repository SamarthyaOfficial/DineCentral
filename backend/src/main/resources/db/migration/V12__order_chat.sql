-- Customer <-> kitchen chat, one conversation per order.
CREATE TABLE order_messages (
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT       NOT NULL REFERENCES orders (id),
    sender_id   BIGINT       NOT NULL REFERENCES users (id),
    sender_role VARCHAR(20)  NOT NULL,
    sender_name VARCHAR(120) NOT NULL,
    body        VARCHAR(300) NOT NULL CHECK (length(btrim(body)) > 0),
    created_at  TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_order_messages_order ON order_messages (order_id, id);
