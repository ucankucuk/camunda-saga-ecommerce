#!/usr/bin/env bash
# Creates one database and one login role per service (database per service, see ADR-0003).
# Runs only when the PostgreSQL data volume is empty.
set -euo pipefail

services=(order inventory payment shipping notification customer catalog)

for service in "${services[@]}"; do
  role="${service}_service"
  database="${service}_db"
  echo "Creating database ${database} owned by ${role}"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<-SQL
    CREATE ROLE ${role} WITH LOGIN PASSWORD '${role}';
    CREATE DATABASE ${database} OWNER ${role};
    REVOKE ALL ON DATABASE ${database} FROM PUBLIC;
SQL
done
