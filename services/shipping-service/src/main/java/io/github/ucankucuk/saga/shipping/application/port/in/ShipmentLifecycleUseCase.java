package io.github.ucankucuk.saga.shipping.application.port.in;

import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.ShipmentId;

/** Moves a shipment through its state machine. All methods throw {@code ShipmentNotFoundException} for unknown ids. */
public interface ShipmentLifecycleUseCase {

    Shipment dispatch(ShipmentId id);

    Shipment deliver(ShipmentId id);

    Shipment cancel(ShipmentId id);
}
