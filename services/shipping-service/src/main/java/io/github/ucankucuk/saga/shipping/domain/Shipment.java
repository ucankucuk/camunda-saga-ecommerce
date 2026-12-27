package io.github.ucankucuk.saga.shipping.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * The delivery of one order to one address. Aggregate root of the shipping service and a state
 * machine, see {@link ShipmentStatus}. Transitions are idempotent: repeating a step keeps the result of
 * the first call, including the tracking number.
 */
public final class Shipment {

    private final ShipmentId id;
    private final OrderId orderId;
    private final PostalAddress address;
    private ShipmentStatus status;
    private TrackingNumber trackingNumber;

    private Shipment(
            ShipmentId id, OrderId orderId, PostalAddress address, ShipmentStatus status, TrackingNumber tracking) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.orderId = Objects.requireNonNull(orderId, "order id must not be null");
        this.address = Objects.requireNonNull(address, "address must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        boolean handedOver = status == ShipmentStatus.DISPATCHED || status == ShipmentStatus.DELIVERED;
        if (handedOver && tracking == null) {
            throw new IllegalArgumentException("a " + status + " shipment needs a tracking number");
        }
        this.trackingNumber = tracking;
    }

    /** Prepares the shipment of an order. The parcel is still in the warehouse. */
    public static Shipment create(OrderId orderId, PostalAddress address) {
        return new Shipment(ShipmentId.newId(), orderId, address, ShipmentStatus.CREATED, null);
    }

    /** Rebuilds a shipment from stored state, for example in a persistence adapter. */
    public static Shipment restore(
            ShipmentId id, OrderId orderId, PostalAddress address, ShipmentStatus status, TrackingNumber tracking) {
        return new Shipment(id, orderId, address, status, tracking);
    }

    /** Whether the parcel still has to be handed to the carrier. */
    public boolean awaitsDispatch() {
        return status == ShipmentStatus.CREATED;
    }

    /** The carrier took the parcel. A repeated call keeps the first tracking number. */
    public void dispatch(TrackingNumber tracking) {
        if (status == ShipmentStatus.DISPATCHED) {
            return;
        }
        requireStatus(ShipmentStatus.CREATED, "dispatch");
        this.trackingNumber = Objects.requireNonNull(tracking, "tracking number must not be null");
        this.status = ShipmentStatus.DISPATCHED;
    }

    public void deliver() {
        if (status == ShipmentStatus.DELIVERED) {
            return;
        }
        requireStatus(ShipmentStatus.DISPATCHED, "deliver");
        this.status = ShipmentStatus.DELIVERED;
    }

    /** Only possible while the parcel is in the warehouse. */
    public void cancel() {
        if (status == ShipmentStatus.CANCELLED) {
            return;
        }
        requireStatus(ShipmentStatus.CREATED, "cancel");
        this.status = ShipmentStatus.CANCELLED;
    }

    private void requireStatus(ShipmentStatus expected, String action) {
        if (status != expected) {
            throw new IllegalShipmentStateException(id, status, action);
        }
    }

    public ShipmentId id() {
        return id;
    }

    public OrderId orderId() {
        return orderId;
    }

    public PostalAddress address() {
        return address;
    }

    public ShipmentStatus status() {
        return status;
    }

    public Optional<TrackingNumber> trackingNumber() {
        return Optional.ofNullable(trackingNumber);
    }
}
