package io.github.ucankucuk.saga.shipping.application.port.out;

import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.TrackingNumber;

/** The parcel service that picks up and delivers parcels, implemented by an adapter. */
public interface Carrier {

    /** Hands the parcel over and returns the tracking number the carrier assigned. */
    TrackingNumber handOver(Shipment shipment);
}
