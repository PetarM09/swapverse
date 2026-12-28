#!/usr/bin/env bash
# Gives each service its own database and its own user. PostgreSQL runs this once, when the volume is new.
set -euo pipefail

create() {
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -v name="$1" -v password="$2" <<'SQL'
CREATE ROLE :"name" LOGIN PASSWORD :'password';
CREATE DATABASE :"name" OWNER :"name";
REVOKE CONNECT ON DATABASE :"name" FROM PUBLIC;
SQL
}

create swapverse_core "$CORE_DB_PASSWORD"
create swapverse_notification "$NOTIFICATION_DB_PASSWORD"
