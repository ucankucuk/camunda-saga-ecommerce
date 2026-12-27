package io.github.ucankucuk.saga.shipping.application.port.in;

import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.ShipmentId;
import java.util.Optional;

/** Reads shipments. */
public interface FindShipmentQuery {

    /** Returns the shipment or throws {@code ShipmentNotFoundException}. */
    Shipment getShipment(ShipmentId id);

    Optional<Shipment> findByOrder(OrderId orderId);
}
