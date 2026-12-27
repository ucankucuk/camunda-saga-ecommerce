package io.github.ucankucuk.saga.order.adapter.out.grpc;

import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc.CustomerServiceBlockingStub;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerStatus;
import io.github.ucankucuk.saga.contracts.customer.v1.GetCustomerRequest;
import io.github.ucankucuk.saga.order.application.port.out.CustomerDirectory;
import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.PostalAddress;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Outbound adapter: reads customers from customer-service over gRPC ({@code saga.customer.v1}). */
@Component
class CustomerGrpcClient implements CustomerDirectory {

    private static final String DEPENDENCY = "customer-service";

    private final CustomerServiceBlockingStub stub;
    private final Duration deadline;

    CustomerGrpcClient(
            CustomerServiceBlockingStub stub, @Value("${order.clients.customer.deadline}") Duration deadline) {
        this.stub = stub;
        this.deadline = deadline;
    }

    @Override
    public Optional<Customer> findCustomer(CustomerId id) {
        var request =
                GetCustomerRequest.newBuilder().setCustomerId(id.toString()).build();
        try {
            var customer = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .getCustomer(request)
                    .getCustomer();
            return Optional.of(toCustomer(customer));
        } catch (StatusRuntimeException e) {
            // NOT_FOUND is an answer, not a failure: the customer does not exist.
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                return Optional.empty();
            }
            throw GrpcErrors.translate(DEPENDENCY, e);
        }
    }

    private static Customer toCustomer(io.github.ucankucuk.saga.contracts.customer.v1.Customer customer) {
        var address = customer.getShippingAddress();
        return new Customer(
                CustomerId.of(customer.getCustomerId()),
                customer.getStatus() == CustomerStatus.CUSTOMER_STATUS_ACTIVE,
                new PostalAddress(
                        address.getRecipient(),
                        address.getStreet(),
                        address.getCity(),
                        address.getPostalCode(),
                        address.getCountryCode()));
    }
}
