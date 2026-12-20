package io.github.ucankucuk.saga.inventory.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/** One row of the stock_reservation table. It has no identity of its own: it lives and dies with its stock item. */
@Embeddable
class ReservationEmbeddable {

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(nullable = false)
    private int quantity;

    protected ReservationEmbeddable() {}

    ReservationEmbeddable(UUID orderId, int quantity) {
        this.orderId = orderId;
        this.quantity = quantity;
    }

    UUID getOrderId() {
        return orderId;
    }

    int getQuantity() {
        return quantity;
    }
}
