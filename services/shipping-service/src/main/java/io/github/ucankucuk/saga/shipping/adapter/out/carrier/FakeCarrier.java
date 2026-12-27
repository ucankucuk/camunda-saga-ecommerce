package io.github.ucankucuk.saga.shipping.adapter.out.carrier;

import io.github.ucankucuk.saga.shipping.application.port.out.Carrier;
import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.TrackingNumber;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/** Stands in for a real parcel service and hands out unique tracking numbers. */
@Component
class FakeCarrier implements Carrier {

    private static final long RANGE = 10_000_000_000L;

    private final AtomicLong next = new AtomicLong(ThreadLocalRandom.current().nextLong(RANGE / 2));

    @Override
    public TrackingNumber handOver(Shipment shipment) {
        return new TrackingNumber("SAGA-%010d".formatted(next.incrementAndGet() % RANGE));
    }
}
