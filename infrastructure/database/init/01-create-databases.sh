
#!/bin/bash

# Stop immediately if any command fails.
set -e

# Create one database and its dedicated user.
create_service_db() {
    local db="$1"
    local role="$2"
    local pass="$3"

    psql -v ON_ERROR_STOP=1 \
        --username "$POSTGRES_USER" \
        --dbname postgres <<EOSQL

CREATE ROLE ${role} LOGIN PASSWORD '${pass}';
CREATE DATABASE ${db} OWNER ${role};
REVOKE ALL ON DATABASE ${db} FROM PUBLIC;
GRANT CONNECT ON DATABASE ${db} TO ${role};

EOSQL
}

# Create databases for all seven services.
create_service_db users_db users_svc "$USERS_DB_PASSWORD"

create_service_db restaurant_db restaurant_svc "$RESTAURANT_DB_PASSWORD"

create_service_db menu_db menu_svc "$MENU_DB_PASSWORD"

create_service_db order_db order_svc "$ORDER_DB_PASSWORD"

create_service_db payment_db payment_svc "$PAYMENT_DB_PASSWORD"

create_service_db delivery_db delivery_svc "$DELIVERY_DB_PASSWORD"

create_service_db notification_db notification_svc "$NOTIFICATION_DB_PASSWORD"

echo "FoodFlow databases and roles created successfully."
