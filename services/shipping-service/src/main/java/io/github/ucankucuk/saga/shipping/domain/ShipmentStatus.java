package io.github.ucankucuk.saga.shipping.domain;

/**
 * The states of a shipment.
 *
 * <pre>
 *   CREATED ─dispatch─▶ DISPATCHED ─deliver─▶ DELIVERED
 *      └────cancel───▶ CANCELLED
 * </pre>
 *
 * Once the parcel is with the carrier it cannot be cancelled any more.
 */
public enum ShipmentStatus {
    CREATED,
    DISPATCHED,
    DELIVERED,
    CANCELLED
}
