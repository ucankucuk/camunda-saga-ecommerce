package io.github.ucankucuk.saga.shipping.application.port.in;

import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.PostalAddress;
import io.github.ucankucuk.saga.shipping.domain.Shipment;

/** Prepares the shipment of an order. At most one shipment per order; a repeated call returns it. */
public interface CreateShipmentUseCase {

    CreationResult createShipment(CreateShipmentCommand command);

    record CreateShipmentCommand(OrderId orderId, PostalAddress address) {}

    /** The shipment and whether this call created it or found it from an earlier call. */
    record CreationResult(Shipment shipment, boolean created) {}
}
