-- Baseline migration of the inventory service.
-- The inventory_db database is owned exclusively by this service (database per service, see ADR-0003).
-- Domain tables are added in phase 2.
CREATE TABLE service_metadata (
    key   VARCHAR(100) PRIMARY KEY,
    value VARCHAR(255) NOT NULL
);

INSERT INTO service_metadata (key, value) VALUES ('owner', 'inventory-service');
