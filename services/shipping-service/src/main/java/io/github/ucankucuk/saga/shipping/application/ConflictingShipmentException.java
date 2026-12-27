package io.github.ucankucuk.saga.shipping.application;

import io.github.ucankucuk.saga.shipping.domain.Shipment;

/** The order already has a shipment to a different address. */
public class ConflictingShipmentException extends RuntimeException {

    public ConflictingShipmentException(Shipment existing) {
        super("Order " + existing.orderId() + " already has shipment " + existing.id() + " to another address");
    }
}
