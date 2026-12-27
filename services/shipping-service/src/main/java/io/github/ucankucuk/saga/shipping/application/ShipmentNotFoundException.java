package io.github.ucankucuk.saga.shipping.application;

import io.github.ucankucuk.saga.shipping.domain.ShipmentId;

/** Thrown when a shipment does not exist. */
public class ShipmentNotFoundException extends RuntimeException {

    public ShipmentNotFoundException(ShipmentId id) {
        super("Shipment " + id + " not found");
    }
}
