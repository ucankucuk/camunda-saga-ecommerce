package io.github.ucankucuk.saga.shipping.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.shipping.TestcontainersConfiguration;
import io.github.ucankucuk.saga.shipping.application.port.out.ShipmentRepository;
import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.PostalAddress;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.ShipmentStatus;
import io.github.ucankucuk.saga.shipping.domain.TrackingNumber;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Checks that the persistence adapter stores and restores the whole aggregate. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ShipmentPersistenceAdapterTests {

    private static final PostalAddress ADDRESS =
            new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR");

    @Autowired
    private ShipmentRepository shipments;

    @Test
    void savesAndRestoresAShipment() {
        var shipment = Shipment.create(OrderId.newId(), ADDRESS);

        shipments.save(shipment);

        assertThat(shipments.findById(shipment.id()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(shipment);
        assertThat(shipments.findByOrderId(shipment.orderId()))
                .get()
                .extracting(Shipment::id)
                .isEqualTo(shipment.id());
    }

    @Test
    void savesTheDispatchWithItsTrackingNumber() {
        var shipment = shipments.save(Shipment.create(OrderId.newId(), ADDRESS));

        shipment.dispatch(new TrackingNumber("SAGA-0000000042"));
        shipments.save(shipment);

        var stored = shipments.findById(shipment.id()).orElseThrow();
        assertThat(stored.status()).isEqualTo(ShipmentStatus.DISPATCHED);
        assertThat(stored.trackingNumber()).contains(new TrackingNumber("SAGA-0000000042"));
    }

    @Test
    void unknownOrderHasNoShipment() {
        assertThat(shipments.findByOrderId(OrderId.newId())).isEmpty();
    }
}
