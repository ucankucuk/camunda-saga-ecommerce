package io.github.ucankucuk.saga.order.domain;

import java.util.Objects;
import java.util.UUID;

/** Identity of an {@link Order}. */
public record OrderId(UUID value) {

    public OrderId {
        Objects.requireNonNull(value, "order id must not be null");
    }

    public static OrderId newId() {
        return new OrderId(UUID.randomUUID());
    }

    public static OrderId of(String value) {
        return new OrderId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
