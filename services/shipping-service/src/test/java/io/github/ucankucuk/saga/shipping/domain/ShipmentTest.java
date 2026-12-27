package io.github.ucankucuk.saga.shipping.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

class ShipmentTest {

    private static final OrderId ORDER = OrderId.newId();
    private static final PostalAddress ADDRESS =
            new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR");
    private static final TrackingNumber TRACKING = new TrackingNumber("SAGA-0000000001");

    @Test
    void aNewShipmentIsWaitingForTheCarrier() {
        var shipment = Shipment.create(ORDER, ADDRESS);

        assertThat(shipment.id()).isNotNull();
        assertThat(shipment.orderId()).isEqualTo(ORDER);
        assertThat(shipment.address()).isEqualTo(ADDRESS);
        assertThat(shipment.status()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(shipment.trackingNumber()).isEmpty();
    }

    @Test
    void dispatchingHandsTheParcelToTheCarrierWithATrackingNumber() {
        var shipment = Shipment.create(ORDER, ADDRESS);

        shipment.dispatch(TRACKING);

        assertThat(shipment.status()).isEqualTo(ShipmentStatus.DISPATCHED);
        assertThat(shipment.trackingNumber()).contains(TRACKING);
    }

    @Test
    void aDispatchedShipmentCanBeDelivered() {
        var shipment = Shipment.create(ORDER, ADDRESS);
        shipment.dispatch(TRACKING);

        shipment.deliver();

        assertThat(shipment.status()).isEqualTo(ShipmentStatus.DELIVERED);
    }

    @Test
    void aShipmentCanBeCancelledBeforeItIsDispatched() {
        var shipment = Shipment.create(ORDER, ADDRESS);

        shipment.cancel();

        assertThat(shipment.status()).isEqualTo(ShipmentStatus.CANCELLED);
    }

    @Test
    void aDispatchedShipmentCannotBeCancelled() {
        var shipment = Shipment.create(ORDER, ADDRESS);
        shipment.dispatch(TRACKING);

        assertThatExceptionOfType(IllegalShipmentStateException.class)
                .isThrownBy(shipment::cancel)
                .withMessageContaining("DISPATCHED");
    }

    @Test
    void repeatingAStepKeepsTheFirstResult() {
        var shipment = Shipment.create(ORDER, ADDRESS);

        shipment.dispatch(TRACKING);
        shipment.dispatch(new TrackingNumber("SAGA-0000000002"));
        shipment.deliver();
        shipment.deliver();

        assertThat(shipment.trackingNumber()).contains(TRACKING);
        assertThat(shipment.status()).isEqualTo(ShipmentStatus.DELIVERED);

        var cancelled = Shipment.create(ORDER, ADDRESS);
        cancelled.cancel();
        cancelled.cancel();
        assertThat(cancelled.status()).isEqualTo(ShipmentStatus.CANCELLED);
    }

    @Test
    void rejectsStepsTheStateMachineDoesNotAllow() {
        var created = Shipment.create(ORDER, ADDRESS);
        assertThatExceptionOfType(IllegalShipmentStateException.class).isThrownBy(created::deliver);

        var cancelled = Shipment.create(ORDER, ADDRESS);
        cancelled.cancel();
        assertThatExceptionOfType(IllegalShipmentStateException.class).isThrownBy(() -> cancelled.dispatch(TRACKING));

        var delivered = Shipment.create(ORDER, ADDRESS);
        delivered.dispatch(TRACKING);
        delivered.deliver();
        assertThatExceptionOfType(IllegalShipmentStateException.class).isThrownBy(delivered::cancel);
    }

    @Test
    void restoresStoredState() {
        var id = ShipmentId.newId();

        var shipment = Shipment.restore(id, ORDER, ADDRESS, ShipmentStatus.DISPATCHED, TRACKING);

        assertThat(shipment.id()).isEqualTo(id);
        assertThat(shipment.trackingNumber()).contains(TRACKING);
    }

    @Test
    void storedDispatchedShipmentsNeedATrackingNumber() {
        var id = ShipmentId.newId();

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> Shipment.restore(id, ORDER, ADDRESS, ShipmentStatus.DISPATCHED, null));
    }
}
