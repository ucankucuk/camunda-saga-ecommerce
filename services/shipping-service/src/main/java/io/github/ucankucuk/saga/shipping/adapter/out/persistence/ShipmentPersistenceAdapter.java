package io.github.ucankucuk.saga.shipping.adapter.out.persistence;

import io.github.ucankucuk.saga.shipping.application.port.out.ShipmentRepository;
import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.PostalAddress;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.ShipmentId;
import io.github.ucankucuk.saga.shipping.domain.TrackingNumber;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class ShipmentPersistenceAdapter implements ShipmentRepository {

    private final ShipmentJpaRepository jpa;

    ShipmentPersistenceAdapter(ShipmentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Shipment save(Shipment shipment) {
        var tracking = shipment.trackingNumber().map(TrackingNumber::value).orElse(null);
        var entity = jpa.findById(shipment.id().value())
                .map(existing -> {
                    existing.update(shipment.status(), tracking);
                    return existing;
                })
                .orElseGet(() -> new ShipmentJpaEntity(
                        shipment.id().value(),
                        shipment.orderId().value(),
                        toEmbeddable(shipment.address()),
                        shipment.status(),
                        tracking));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Shipment> findById(ShipmentId id) {
        return jpa.findById(id.value()).map(ShipmentPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Shipment> findByOrderId(OrderId orderId) {
        return jpa.findByOrderId(orderId.value()).map(ShipmentPersistenceAdapter::toDomain);
    }

    private static ShipmentAddressEmbeddable toEmbeddable(PostalAddress address) {
        return new ShipmentAddressEmbeddable(
                address.recipient(), address.street(), address.city(), address.postalCode(), address.countryCode());
    }

    private static Shipment toDomain(ShipmentJpaEntity entity) {
        var address = entity.getAddress();
        return Shipment.restore(
                new ShipmentId(entity.getId()),
                new OrderId(entity.getOrderId()),
                new PostalAddress(
                        address.getRecipient(),
                        address.getStreet(),
                        address.getCity(),
                        address.getPostalCode(),
                        address.getCountryCode()),
                entity.getStatus(),
                entity.getTrackingNumber() == null ? null : new TrackingNumber(entity.getTrackingNumber()));
    }
}
