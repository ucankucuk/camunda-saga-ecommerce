CREATE TABLE stock_item (
    product_id       UUID    PRIMARY KEY,
    quantity_on_hand INTEGER NOT NULL CHECK (quantity_on_hand >= 0),
    version          BIGINT  NOT NULL
);

-- Units held for an order. One row per product and order, so a retried reservation cannot be stored twice.
CREATE TABLE stock_reservation (
    product_id UUID    NOT NULL REFERENCES stock_item (product_id) ON DELETE CASCADE,
    order_id   UUID    NOT NULL,
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (product_id, order_id)
);
