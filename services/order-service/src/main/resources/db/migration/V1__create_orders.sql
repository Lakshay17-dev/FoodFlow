CREATE TABLE orders (
    id              UUID          PRIMARY KEY,
    customer_id     UUID          NOT NULL,
    restaurant_id   UUID          NOT NULL,
    status          VARCHAR(30)   NOT NULL,
    total_amount    NUMERIC(12,2) NOT NULL,
    currency        CHAR(3)       NOT NULL,
    idempotency_key VARCHAR(80)   NOT NULL,
    request_hash    CHAR(64)      NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version         BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_orders_total CHECK (total_amount > 0),
    CONSTRAINT ck_orders_status CHECK (
        status IN ('PENDING','RESTAURANT_ACCEPTED','REJECTED',
        'PAYMENT_AUTHORIZED','PAYMENT_FAILED','CONFIRMED',
        'OUT_FOR_DELIVERY','DELIVERED','CANCELLED')
    )
);

CREATE UNIQUE INDEX uq_orders_customer_idem
    ON orders (customer_id, idempotency_key);

CREATE INDEX idx_orders_customer_created
    ON orders (customer_id, created_at DESC);

CREATE TABLE order_items (
    id           UUID          PRIMARY KEY,
    order_id     UUID          NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    menu_item_id UUID          NOT NULL,
    name         VARCHAR(120)  NOT NULL,
    quantity     INTEGER       NOT NULL,
    unit_price   NUMERIC(10,2) NOT NULL,
    CONSTRAINT ck_order_items_qty CHECK (quantity BETWEEN 1 AND 20)
);

CREATE INDEX idx_order_items_order ON order_items (order_id);

CREATE TABLE processed_events (
    event_id     UUID        PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);