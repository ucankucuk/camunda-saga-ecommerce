package io.github.ucankucuk.saga.order.application;

import io.github.ucankucuk.saga.order.domain.OrderId;

/** Thrown when an order does not exist. */
public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(OrderId id) {
        super("Order " + id + " not found");
    }
}
