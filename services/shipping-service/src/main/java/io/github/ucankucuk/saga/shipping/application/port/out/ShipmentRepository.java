package io.github.ucankucuk.saga.shipping.application.port.out;

import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.ShipmentId;
import java.util.Optional;

/** Storage of shipments, implemented by a persistence adapter. */
public interface ShipmentRepository {

    Shipment save(Shipment shipment);

    Optional<Shipment> findById(ShipmentId id);

    Optional<Shipment> findByOrderId(OrderId orderId);
}
