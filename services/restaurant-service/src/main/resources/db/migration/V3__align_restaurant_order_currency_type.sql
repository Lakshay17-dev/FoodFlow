ALTER TABLE restaurant_orders
ALTER COLUMN currency TYPE VARCHAR(3)
USING BTRIM(currency)::VARCHAR(3);