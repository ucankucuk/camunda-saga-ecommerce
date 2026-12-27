package io.github.ucankucuk.saga.shipping.domain;

/** The state machine does not allow this action in the current status. */
public class IllegalShipmentStateException extends RuntimeException {

    private final ShipmentStatus currentStatus;

    public IllegalShipmentStateException(ShipmentId id, ShipmentStatus currentStatus, String action) {
        super("Shipment " + id + " is " + currentStatus + " and cannot " + action);
        this.currentStatus = currentStatus;
    }

    public ShipmentStatus currentStatus() {
        return currentStatus;
    }
}
