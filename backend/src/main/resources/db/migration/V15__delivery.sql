-- Home delivery: a RIDER role, delivery details on orders, and the "out for delivery" stage.
ALTER TABLE users DROP CONSTRAINT users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check CHECK (role IN ('CUSTOMER', 'KITCHEN', 'STAFF', 'MANAGER', 'RIDER'));
ALTER TABLE users DROP CONSTRAINT users_employee_has_branch;
ALTER TABLE users ADD CONSTRAINT users_employee_has_branch CHECK (role NOT IN ('KITCHEN', 'STAFF', 'RIDER') OR branch_id IS NOT NULL);

ALTER TABLE orders DROP CONSTRAINT orders_status_check;
ALTER TABLE orders ADD CONSTRAINT orders_status_check
    CHECK (status IN ('PENDING_PAYMENT','PAID','PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED','CANCELLED'));

ALTER TABLE orders ADD COLUMN fulfilment_type VARCHAR(10) NOT NULL DEFAULT 'PICKUP' CHECK (fulfilment_type IN ('PICKUP','DELIVERY'));
ALTER TABLE orders ADD COLUMN delivery_address      VARCHAR(250);
ALTER TABLE orders ADD COLUMN delivery_phone        VARCHAR(20);
ALTER TABLE orders ADD COLUMN delivery_fee          NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (delivery_fee >= 0);
-- Who delivers: our own riders (OWN) or a delivery company (DOORDASH).
ALTER TABLE orders ADD COLUMN delivery_provider     VARCHAR(10) CHECK (delivery_provider IN ('OWN','DOORDASH'));
ALTER TABLE orders ADD COLUMN rider_id              BIGINT REFERENCES users (id);
ALTER TABLE orders ADD COLUMN delivery_external_id  VARCHAR(60);
ALTER TABLE orders ADD COLUMN delivery_status       VARCHAR(40);
ALTER TABLE orders ADD COLUMN delivery_tracking_url VARCHAR(500);
ALTER TABLE orders ADD COLUMN out_for_delivery_at   TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN delivered_at          TIMESTAMPTZ;
ALTER TABLE orders ADD CONSTRAINT orders_delivery_has_address
    CHECK (fulfilment_type = 'PICKUP' OR (delivery_address IS NOT NULL AND delivery_phone IS NOT NULL));
CREATE INDEX idx_orders_rider ON orders (rider_id);
