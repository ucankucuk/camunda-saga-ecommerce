-- "order" is a reserved word, hence "orders". The unique idempotency_key turns a retried request
-- into a lookup of the order the first request placed.
CREATE TABLE orders (
    id                    UUID         PRIMARY KEY,
    idempotency_key       VARCHAR(100) NOT NULL UNIQUE,
    customer_id           UUID         NOT NULL,
    shipping_recipient    VARCHAR(200) NOT NULL,
    shipping_street       VARCHAR(200) NOT NULL,
    shipping_city         VARCHAR(200) NOT NULL,
    shipping_postal_code  VARCHAR(200) NOT NULL,
    shipping_country_code VARCHAR(2)   NOT NULL,
    status                VARCHAR(16)  NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED')),
    rejection_reason      VARCHAR(500),
    version               BIGINT       NOT NULL,
    CHECK ((status = 'REJECTED') = (rejection_reason IS NOT NULL))
);

CREATE INDEX orders_customer_id_idx ON orders (customer_id);

-- Lines are a value collection of the order: no own id, removed together with the order.
CREATE TABLE order_line (
    order_id            UUID           NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    line_no             INTEGER        NOT NULL,
    product_id          UUID           NOT NULL,
    sku                 VARCHAR(64)    NOT NULL,
    product_name        VARCHAR(200)   NOT NULL,
    unit_price_amount   NUMERIC(19, 4) NOT NULL CHECK (unit_price_amount >= 0),
    unit_price_currency VARCHAR(3)     NOT NULL,
    quantity            INTEGER        NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, line_no),
    UNIQUE (order_id, product_id)
);
