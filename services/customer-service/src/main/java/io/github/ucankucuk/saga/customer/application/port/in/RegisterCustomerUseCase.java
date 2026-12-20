package io.github.ucankucuk.saga.customer.application.port.in;

import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.EmailAddress;
import io.github.ucankucuk.saga.customer.domain.Money;
import io.github.ucankucuk.saga.customer.domain.PostalAddress;

/** Registers a new customer. */
public interface RegisterCustomerUseCase {

    Customer registerCustomer(RegisterCustomerCommand command);

    record RegisterCustomerCommand(
            String fullName, EmailAddress email, PostalAddress shippingAddress, Money creditLimit) {}
}
