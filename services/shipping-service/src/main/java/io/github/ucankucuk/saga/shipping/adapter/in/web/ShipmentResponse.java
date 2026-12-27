package io.github.ucankucuk.saga.shipping.adapter.in.web;

import io.github.ucankucuk.saga.shipping.domain.Shipment;
import io.github.ucankucuk.saga.shipping.domain.TrackingNumber;

record ShipmentResponse(String id, String orderId, PostalAddressDto address, String status, String trackingNumber) {

    static ShipmentResponse from(Shipment shipment) {
        return new ShipmentResponse(
                shipment.id().toString(),
                shipment.orderId().toString(),
                PostalAddressDto.from(shipment.address()),
                shipment.status().name(),
                shipment.trackingNumber().map(TrackingNumber::value).orElse(null));
    }
}
