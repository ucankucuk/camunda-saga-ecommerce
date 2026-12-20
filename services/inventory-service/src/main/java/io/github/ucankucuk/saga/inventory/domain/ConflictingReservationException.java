package io.github.ucankucuk.saga.inventory.domain;

/** The order already holds a reservation with a different quantity. */
public class ConflictingReservationException extends RuntimeException {

    public ConflictingReservationException(ProductId productId, Reservation existing, int requested) {
        super("Order " + existing.orderId() + " already reserved " + existing.quantity() + " of product " + productId
                + ", cannot reserve " + requested);
    }
}
