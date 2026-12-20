package io.github.ucankucuk.saga.inventory.domain;

import java.util.Objects;

/** Units of a stock item that are held for one order until it ships or is cancelled. */
public record Reservation(OrderId orderId, int quantity) {

    public Reservation {
        Objects.requireNonNull(orderId, "order id must not be null");
        if (quantity <= 0) {
            throw new IllegalArgumentException("reserved quantity must be positive: " + quantity);
        }
    }
}
