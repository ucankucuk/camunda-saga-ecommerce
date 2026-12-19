CREATE TABLE product (
    id            UUID           PRIMARY KEY,
    sku           VARCHAR(32)    NOT NULL UNIQUE,
    name          VARCHAR(200)   NOT NULL,
    price_amount  NUMERIC(19, 4) NOT NULL CHECK (price_amount >= 0),
    currency      VARCHAR(3)     NOT NULL,
    active        BOOLEAN        NOT NULL,
    version       BIGINT         NOT NULL
);
