#!/usr/bin/env bash
# Applies every migration of the core service, in version order, to an EMPTY PostgreSQL database
# and checks the resulting schema. Connection comes from the standard PG* environment variables.
# Never point this at a database that holds data you care about.
set -euo pipefail
cd "$(dirname "$0")/.."

EXPECTED_TABLES="${EXPECTED_TABLES:-30}"

existing=$(psql -v ON_ERROR_STOP=1 -Atc "select count(*) from information_schema.tables where table_schema = 'public'")
if [[ "$existing" != "0" ]]; then
  echo "Refusing to run: schema public already has $existing tables (expected an empty database)." >&2
  exit 1
fi

for f in $(ls core/src/main/resources/db/migration/V*__*.sql | sort -V); do
  echo "Applying $f"
  psql -v ON_ERROR_STOP=1 -q -f "$f"
done

tables=$(psql -v ON_ERROR_STOP=1 -Atc "select count(*) from information_schema.tables where table_schema = 'public' and table_type = 'BASE TABLE'")
echo "Tables in public schema: $tables (expected $EXPECTED_TABLES)"
[[ "$tables" == "$EXPECTED_TABLES" ]] || { echo "Unexpected table count" >&2; exit 1; }
echo "Migrations OK"
