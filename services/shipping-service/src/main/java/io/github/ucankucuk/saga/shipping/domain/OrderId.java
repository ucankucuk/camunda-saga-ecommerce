package io.github.ucankucuk.saga.shipping.domain;

import java.util.Objects;
import java.util.UUID;

/** Identity of an order. The order belongs to order-service; shipping only refers to it. */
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
