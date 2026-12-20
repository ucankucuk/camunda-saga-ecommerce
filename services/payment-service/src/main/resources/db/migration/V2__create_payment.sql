-- One payment per order: the unique order_id makes a retried authorization find the existing payment.
CREATE TABLE payment (
    id                 UUID           PRIMARY KEY,
    order_id           UUID           NOT NULL UNIQUE,
    customer_id        UUID           NOT NULL,
    amount             NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    currency           VARCHAR(3)     NOT NULL,
    status             VARCHAR(16)    NOT NULL
        CHECK (status IN ('AUTHORIZED', 'DECLINED', 'CAPTURED', 'CANCELLED', 'REFUNDED')),
    authorization_code VARCHAR(64),
    decline_reason     VARCHAR(500),
    version            BIGINT         NOT NULL
);
