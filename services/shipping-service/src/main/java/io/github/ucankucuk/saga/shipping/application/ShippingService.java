package io.github.ucankucuk.saga.shipping.application;

import io.github.ucankucuk.saga.shipping.application.port.in.CreateShipmentUseCase;
import io.github.ucankucuk.saga.shipping.application.port.in.FindShipmentQuery;
import io.github.ucankucuk.saga.shipping.application.port.in.ShipmentLifecycleUseCase;
import io.github.ucankucuk.saga.shipping.application.port.out.Carrier;
import io.github.ucankucuk.saga.shipping.application.port.out.ShipmentRepository;
import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.ShipmentId;
import java.util.Optional;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ShippingService implements CreateShipmentUseCase, ShipmentLifecycleUseCase, FindShipmentQuery {

    private final ShipmentRepository shipments;
    private final Carrier carrier;

    ShippingService(ShipmentRepository shipments, Carrier carrier) {
        this.shipments = shipments;
        this.carrier = carrier;
    }

    @Override
    public CreationResult createShipment(CreateShipmentCommand command) {
        var existing = shipments.findByOrderId(command.orderId());
        if (existing.isPresent()) {
            if (!existing.get().address().equals(command.address())) {
                throw new ConflictingShipmentException(existing.get());
            }
            return new CreationResult(existing.get(), false);
        }
        return new CreationResult(shipments.save(Shipment.create(command.orderId(), command.address())), true);
    }

    /** The carrier is only asked while the parcel waits, so a repeated dispatch gets no second tracking number. */
    @Override
    public Shipment dispatch(ShipmentId id) {
        return change(id, shipment -> {
            var tracking = shipment.awaitsDispatch() ? carrier.handOver(shipment) : null;
            shipment.dispatch(tracking);
        });
    }

    @Override
    public Shipment deliver(ShipmentId id) {
        return change(id, Shipment::deliver);
    }

    @Override
    public Shipment cancel(ShipmentId id) {
        return change(id, Shipment::cancel);
    }

    @Override
    @Transactional(readOnly = true)
    public Shipment getShipment(ShipmentId id) {
        return load(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shipment> findByOrder(OrderId orderId) {
        return shipments.findByOrderId(orderId);
    }

    private Shipment change(ShipmentId id, Consumer<Shipment> action) {
        var shipment = load(id);
        action.accept(shipment);
        return shipments.save(shipment);
    }

    private Shipment load(ShipmentId id) {
        return shipments.findById(id).orElseThrow(() -> new ShipmentNotFoundException(id));
    }
}
