package io.github.ucankucuk.saga.order.application.port.out;

import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.PostalAddress;
import java.util.Optional;

/**
 * The customers, owned by customer-service. Implemented by a gRPC client adapter.
 *
 * <p>Throws {@code DependencyUnavailableException} when the customer service does not answer in time.
 */
public interface CustomerDirectory {

    /** Empty when the customer does not exist. */
    Optional<Customer> findCustomer(CustomerId id);

    record Customer(CustomerId id, boolean active, PostalAddress shippingAddress) {}
}
