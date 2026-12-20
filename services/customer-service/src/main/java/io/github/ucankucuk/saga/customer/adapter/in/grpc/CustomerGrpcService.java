package io.github.ucankucuk.saga.customer.adapter.in.grpc;

import io.github.ucankucuk.saga.contracts.common.v1.Money;
import io.github.ucankucuk.saga.contracts.common.v1.PostalAddress;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerStatus;
import io.github.ucankucuk.saga.contracts.customer.v1.GetCustomerRequest;
import io.github.ucankucuk.saga.contracts.customer.v1.GetCustomerResponse;
import io.github.ucankucuk.saga.customer.application.CustomerNotFoundException;
import io.github.ucankucuk.saga.customer.application.port.in.FindCustomerQuery;
import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerId;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

/** Inbound gRPC adapter for the {@code saga.customer.v1.CustomerService} contract (ADR-0008). */
@GrpcService
public class CustomerGrpcService extends CustomerServiceGrpc.CustomerServiceImplBase {

    private final FindCustomerQuery findCustomer;

    public CustomerGrpcService(FindCustomerQuery findCustomer) {
        this.findCustomer = findCustomer;
    }

    @Override
    public void getCustomer(GetCustomerRequest request, StreamObserver<GetCustomerResponse> responseObserver) {
        CustomerId id;
        try {
            id = CustomerId.of(request.getCustomerId());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("customer_id must be a UUID")
                    .asRuntimeException());
            return;
        }

        Customer customer;
        try {
            customer = findCustomer.getCustomer(id);
        } catch (CustomerNotFoundException e) {
            responseObserver.onError(
                    Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
            return;
        }

        responseObserver.onNext(
                GetCustomerResponse.newBuilder().setCustomer(toProto(customer)).build());
        responseObserver.onCompleted();
    }

    private static io.github.ucankucuk.saga.contracts.customer.v1.Customer toProto(Customer customer) {
        var address = customer.shippingAddress();
        return io.github.ucankucuk.saga.contracts.customer.v1.Customer.newBuilder()
                .setCustomerId(customer.id().toString())
                .setFullName(customer.fullName())
                .setEmail(customer.email().value())
                .setShippingAddress(PostalAddress.newBuilder()
                        .setRecipient(address.recipient())
                        .setStreet(address.street())
                        .setCity(address.city())
                        .setPostalCode(address.postalCode())
                        .setCountryCode(address.countryCode()))
                // No credit is reserved yet, so the whole limit is available. Payment reservations
                // arrive with the saga in phase 3 and will reduce this value.
                .setAvailableCredit(Money.newBuilder()
                        .setCurrencyCode(customer.creditLimit().currency().getCurrencyCode())
                        .setAmountMinor(customer.creditLimit().toMinorUnits()))
                .setStatus(toProto(customer.status()))
                .build();
    }

    private static CustomerStatus toProto(io.github.ucankucuk.saga.customer.domain.CustomerStatus status) {
        return switch (status) {
            case ACTIVE -> CustomerStatus.CUSTOMER_STATUS_ACTIVE;
            case BLOCKED -> CustomerStatus.CUSTOMER_STATUS_BLOCKED;
        };
    }
}
