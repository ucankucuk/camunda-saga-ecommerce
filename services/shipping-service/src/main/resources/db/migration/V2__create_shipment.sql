-- One shipment per order: the unique order_id makes a retried request find the existing shipment.
CREATE TABLE shipment (
    id                   UUID         PRIMARY KEY,
    order_id             UUID         NOT NULL UNIQUE,
    address_recipient    VARCHAR(200) NOT NULL,
    address_street       VARCHAR(200) NOT NULL,
    address_city         VARCHAR(200) NOT NULL,
    address_postal_code  VARCHAR(200) NOT NULL,
    address_country_code VARCHAR(2)   NOT NULL,
    status               VARCHAR(16)  NOT NULL CHECK (status IN ('CREATED', 'DISPATCHED', 'DELIVERED', 'CANCELLED')),
    tracking_number      VARCHAR(32)  UNIQUE,
    version              BIGINT       NOT NULL
);
