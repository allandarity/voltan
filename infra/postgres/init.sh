#!/bin/sh
# One database and owner per service. Safe to run again: dev.sh does, so new services get theirs on an existing volume.
set -eu
create() {
  psql -q -v ON_ERROR_STOP=1 -U "${POSTGRES_USER:-postgres}" -v name="$1" -v pw="$2" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'name', :'pw')
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'name') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'name', :'name')
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'name') \gexec
REVOKE CONNECT ON DATABASE :"name" FROM PUBLIC;
SQL
}
create keycloak "$KEYCLOAK_DB_PASSWORD"
create library "$LIBRARY_DB_PASSWORD"
create watchlist "$WATCHLIST_DB_PASSWORD"
create requests "$REQUESTS_DB_PASSWORD"
