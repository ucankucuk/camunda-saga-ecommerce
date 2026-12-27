package io.github.ucankucuk.saga.shipping.adapter.out.carrier;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.PostalAddress;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import org.junit.jupiter.api.Test;

class FakeCarrierTest {

    @Test
    void handsOutDifferentTrackingNumbers() {
        var carrier = new FakeCarrier();
        var shipment = Shipment.create(OrderId.newId(), new PostalAddress("Ada", "Street 1", "City", "1", "TR"));

        var first = carrier.handOver(shipment);
        var second = carrier.handOver(shipment);

        assertThat(first.value()).startsWith("SAGA-");
        assertThat(first).isNotEqualTo(second);
    }
}
