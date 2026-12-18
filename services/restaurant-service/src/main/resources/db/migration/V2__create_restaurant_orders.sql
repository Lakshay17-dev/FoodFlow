CREATE TABLE restaurant_orders (
    order_id      UUID           PRIMARY KEY,
    restaurant_id UUID           NOT NULL,
    customer_id   UUID           NOT NULL,
    total_amount  NUMERIC(12,2)  NOT NULL,
    currency      CHAR(3)        NOT NULL,
    items_summary VARCHAR(1000)  NOT NULL,
    status        VARCHAR(30)    NOT NULL,
    reason        VARCHAR(300),
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    decided_at    TIMESTAMPTZ,
    version       BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT ck_restaurant_orders_status
        CHECK (status IN ('PENDING_DECISION', 'ACCEPTED', 'REJECTED'))
);

CREATE INDEX idx_restaurant_orders_restaurant_status
    ON restaurant_orders (restaurant_id, status, created_at);

CREATE TABLE processed_events (
    event_id     UUID        PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);