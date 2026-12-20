package io.github.ucankucuk.saga.customer.application;

import io.github.ucankucuk.saga.customer.domain.CustomerId;

/** Thrown when a customer does not exist. */
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(CustomerId id) {
        super("Customer " + id + " not found");
    }
}
