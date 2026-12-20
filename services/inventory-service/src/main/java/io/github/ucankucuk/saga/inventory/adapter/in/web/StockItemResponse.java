package io.github.ucankucuk.saga.inventory.adapter.in.web;

import io.github.ucankucuk.saga.inventory.domain.StockItem;
import java.util.List;

record StockItemResponse(
        String productId,
        int quantityOnHand,
        int reservedQuantity,
        int availableQuantity,
        List<ReservationResponse> reservations) {

    record ReservationResponse(String orderId, int quantity) {}

    static StockItemResponse from(StockItem item) {
        return new StockItemResponse(
                item.productId().toString(),
                item.quantityOnHand(),
                item.reservedQuantity(),
                item.availableQuantity(),
                item.reservations().stream()
                        .map(r -> new ReservationResponse(r.orderId().toString(), r.quantity()))
                        .toList());
    }
}
