package io.github.ucankucuk.saga.order.application;

import io.github.ucankucuk.saga.order.domain.Order;

/** The idempotency key was already used for a different request. */
public class ConflictingOrderException extends RuntimeException {

    public ConflictingOrderException(Order existing) {
        super("Idempotency key " + existing.idempotencyKey().value() + " was already used for order " + existing.id()
                + " with other content");
    }
}
