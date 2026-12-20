package io.github.ucankucuk.saga.payment.domain;

import java.util.Objects;
import java.util.UUID;

/** Identity of a customer. The customer belongs to customer-service; payment only refers to it. */
public record CustomerId(UUID value) {

    public CustomerId {
        Objects.requireNonNull(value, "customer id must not be null");
    }

    public static CustomerId newId() {
        return new CustomerId(UUID.randomUUID());
    }

    public static CustomerId of(String value) {
        return new CustomerId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
