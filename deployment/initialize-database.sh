#!/bin/sh
set -eu
: "${DB_HOST:?Missing DB_HOST}"
: "${DB_PORT:?Missing DB_PORT}"
: "${DB_NAME:?Missing DB_NAME}"
: "${DB_USER:?Missing DB_USER}"
: "${DB_PASSWORD:?Missing DB_PASSWORD}"
case "$DB_HOST" in
    *.railway.internal) ;;
    *) echo 'Initialization requires a Railway internal database' >&2; exit 1 ;;
esac
export MYSQL_PWD="$DB_PASSWORD"
database() {
    mysql --protocol=TCP --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" \
        --default-character-set=utf8mb4 --batch --skip-column-names "$DB_NAME" "$@"
}
ready=0
for attempt in 1 2 3 4 5 6; do
    if database -e 'SELECT 1' >/dev/null 2>&1; then ready=1; break; fi
    sleep 5
done
[ "$ready" = 1 ] || { echo 'Database unavailable' >&2; exit 1; }
has_products=$(database -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='products'")
if [ "$has_products" = 0 ]; then database < /init/products.sql; fi
for migration in \
    sql/001-inventory.sql accounts.sql sql/002-account-usernames.sql db/orders.sql \
    sql/003-catalog.sql sql/004-customer.sql db/005-order-history.sql \
    sql/006-expanded-catalog.sql sql/007-support-chat.sql sql/008-product-promotions.sql \
    sql/009-complete-product-content.sql sql/010-order-fulfillment.sql \
    sql/011-order-returns.sql sql/012-return-refunds.sql sql/013-order-notifications.sql \
    sql/014-commerce-updates.sql sql/015-manager-notifications.sql sql/016-return-receiving.sql; do
    echo "Applying $migration"
    database < "/init/$migration" >/dev/null
done
if [ -n "${DEMO_MANAGER_HASH:-}" ] && [ -n "${DEMO_CUSTOMER_HASH:-}" ]; then
    database <<SQL
INSERT INTO accounts(username,email,display_name,role,password_hash,local_only)
VALUES('managerdemo','manager@tunashop.example','Quản lý demo','ADMIN','$DEMO_MANAGER_HASH',FALSE),
('customerdemo','customer@tunashop.example','Khách demo','CUSTOMER','$DEMO_CUSTOMER_HASH',FALSE)
ON DUPLICATE KEY UPDATE id=id;
SQL
fi
database -e "SELECT COUNT(*) AS products FROM products; SELECT COUNT(*) AS demo_accounts FROM accounts WHERE username IN ('managerdemo','customerdemo') AND local_only=FALSE"
echo 'SHOP_DATABASE_READY'
