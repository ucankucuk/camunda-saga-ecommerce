package io.github.ucankucuk.saga.shipping.adapter.out.persistence;

import io.github.ucankucuk.saga.shipping.domain.ShipmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;

@Entity
@Table(name = "shipment")
class ShipmentJpaEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Embedded
    private ShipmentAddressEmbeddable address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ShipmentStatus status;

    @Column(name = "tracking_number", unique = true, length = 32)
    private String trackingNumber;

    @Version
    private long version;

    protected ShipmentJpaEntity() {}

    ShipmentJpaEntity(
            UUID id, UUID orderId, ShipmentAddressEmbeddable address, ShipmentStatus status, String trackingNumber) {
        this.id = id;
        this.orderId = orderId;
        this.address = address;
        this.status = status;
        this.trackingNumber = trackingNumber;
    }

    void update(ShipmentStatus status, String trackingNumber) {
        this.status = status;
        this.trackingNumber = trackingNumber;
    }

    UUID getId() {
        return id;
    }

    UUID getOrderId() {
        return orderId;
    }

    ShipmentAddressEmbeddable getAddress() {
        return address;
    }

    ShipmentStatus getStatus() {
        return status;
    }

    String getTrackingNumber() {
        return trackingNumber;
    }
}
