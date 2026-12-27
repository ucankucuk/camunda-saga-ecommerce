package io.github.ucankucuk.saga.order.domain;

/**
 * The key the client sent with the request that placed an order. Sending the same request again
 * with the same key returns the same order instead of placing a second one.
 */
public record IdempotencyKey(String value) {

    private static final int MAX_LENGTH = 100;

    public IdempotencyKey {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("idempotency key must not be blank");
        }
        value = value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("idempotency key must not be longer than " + MAX_LENGTH);
        }
    }
}
