CREATE TABLE customer (
    id                    UUID           PRIMARY KEY,
    full_name             VARCHAR(200)   NOT NULL,
    email                 VARCHAR(254)   NOT NULL UNIQUE,
    shipping_recipient    VARCHAR(200)   NOT NULL,
    shipping_street       VARCHAR(200)   NOT NULL,
    shipping_city         VARCHAR(200)   NOT NULL,
    shipping_postal_code  VARCHAR(200)   NOT NULL,
    shipping_country_code VARCHAR(2)     NOT NULL,
    credit_limit_amount   NUMERIC(19, 4) NOT NULL CHECK (credit_limit_amount >= 0),
    credit_limit_currency VARCHAR(3)     NOT NULL,
    status                VARCHAR(16)    NOT NULL CHECK (status IN ('ACTIVE', 'BLOCKED')),
    version               BIGINT         NOT NULL
);
