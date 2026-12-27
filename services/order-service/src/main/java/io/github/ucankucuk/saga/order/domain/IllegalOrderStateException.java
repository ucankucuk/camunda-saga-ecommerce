package io.github.ucankucuk.saga.order.domain;

/** The state machine does not allow this action in the current status. */
public class IllegalOrderStateException extends RuntimeException {

    private final OrderStatus currentStatus;

    public IllegalOrderStateException(OrderId id, OrderStatus currentStatus, String action) {
        super("Order " + id + " is " + currentStatus + " and cannot " + action);
        this.currentStatus = currentStatus;
    }

    public OrderStatus currentStatus() {
        return currentStatus;
    }
}
