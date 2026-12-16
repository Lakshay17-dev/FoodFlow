CREATE TABLE restaurants (
    id          UUID           PRIMARY KEY,
    owner_id    UUID           NOT NULL,
    name        VARCHAR(120)   NOT NULL,
    description VARCHAR(1000),
    cuisine     VARCHAR(60)    NOT NULL,
    city        VARCHAR(80)    NOT NULL,
    address     VARCHAR(300)   NOT NULL,
    is_open     BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    version     BIGINT         NOT NULL DEFAULT 0
);

-- owner_id belongs to another service's database: deliberately no foreign key.
CREATE INDEX idx_restaurants_owner ON restaurants (owner_id);

-- Supports case-insensitive city/cuisine and availability filtering.
CREATE INDEX idx_restaurants_city_cuisine_open
    ON restaurants (lower(city), lower(cuisine), is_open);

-- An owner cannot register two restaurants with the same name.
CREATE UNIQUE INDEX uq_restaurants_owner_name
    ON restaurants (owner_id, lower(name));