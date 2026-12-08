#!/bin/sh
set -eu
shop_port="${PORT:-8080}"
case "$shop_port" in
    ''|*[!0-9]*) echo 'PORT must be numeric' >&2; exit 1 ;;
esac
if [ "$shop_port" -lt 1 ] || [ "$shop_port" -gt 65535 ]; then
    echo 'PORT must be between 1 and 65535' >&2
    exit 1
fi
: "${DB_URL:?Set the JDBC URL for the public demo database}"
: "${DB_USER:?Set the database user}"
sed "s/__PORT__/$shop_port/g" /usr/local/tomcat/conf/server.template.xml > /usr/local/tomcat/conf/server.xml
exec catalina.sh run
