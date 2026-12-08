FROM mysql:8
COPY products.sql /init/products.sql
COPY sql/ /init/sql/
COPY db/orders.sql db/005-order-history.sql /init/db/
COPY scripts/accounts.sql /init/accounts.sql
COPY deployment/initialize-database.sh /init/initialize.sh
ENTRYPOINT ["/bin/sh", "/init/initialize.sh"]
