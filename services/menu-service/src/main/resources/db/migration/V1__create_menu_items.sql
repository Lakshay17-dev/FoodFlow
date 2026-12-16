CREATE TABLE menu_items (
    id            UUID          PRIMARY KEY,
    restaurant_id UUID          NOT NULL,
    name          VARCHAR(120)  NOT NULL,
    description   VARCHAR(500),
    category      VARCHAR(60)   NOT NULL DEFAULT 'General',
    price         NUMERIC(10,2) NOT NULL,
    available     BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version       BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_menu_items_price CHECK (price > 0)
);

-- restaurant_id belongs to another service; no cross-service foreign key.
CREATE INDEX idx_menu_items_restaurant_category
    ON menu_items (restaurant_id, category);

CREATE UNIQUE INDEX uq_menu_items_restaurant_name
    ON menu_items (restaurant_id, lower(name));
