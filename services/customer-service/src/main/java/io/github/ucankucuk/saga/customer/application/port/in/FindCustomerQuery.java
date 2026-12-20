package io.github.ucankucuk.saga.customer.application.port.in;

import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerId;

/** Reads customers. */
public interface FindCustomerQuery {

    /** Returns the customer or throws {@code CustomerNotFoundException}. */
    Customer getCustomer(CustomerId id);
}
