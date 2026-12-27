package io.github.ucankucuk.saga.shipping.domain;

import java.util.Objects;
import java.util.UUID;

/** Identity of a {@link Shipment}. */
public record ShipmentId(UUID value) {

    public ShipmentId {
        Objects.requireNonNull(value, "shipment id must not be null");
    }

    public static ShipmentId newId() {
        return new ShipmentId(UUID.randomUUID());
    }

    public static ShipmentId of(String value) {
        return new ShipmentId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
