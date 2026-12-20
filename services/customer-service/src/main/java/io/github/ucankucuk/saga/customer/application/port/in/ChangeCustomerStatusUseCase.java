package io.github.ucankucuk.saga.customer.application.port.in;

import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerId;

/** Blocks or unblocks a customer. Both throw {@code CustomerNotFoundException} for unknown ids. */
public interface ChangeCustomerStatusUseCase {

    Customer block(CustomerId id);

    Customer unblock(CustomerId id);
}
