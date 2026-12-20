package io.github.ucankucuk.saga.customer.application.port.out;

import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerId;
import io.github.ucankucuk.saga.customer.domain.EmailAddress;
import java.util.Optional;

/** Storage of customers, implemented by a persistence adapter. */
public interface CustomerRepository {

    Customer save(Customer customer);

    Optional<Customer> findById(CustomerId id);

    boolean existsByEmail(EmailAddress email);
}
