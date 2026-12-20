package io.github.ucankucuk.saga.customer.adapter.in.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc.CustomerServiceBlockingStub;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerStatus;
import io.github.ucankucuk.saga.contracts.customer.v1.GetCustomerRequest;
import io.github.ucankucuk.saga.customer.GrpcServerPortListener;
import io.github.ucankucuk.saga.customer.TestcontainersConfiguration;
import io.github.ucankucuk.saga.customer.application.port.in.ChangeCustomerStatusUseCase;
import io.github.ucankucuk.saga.customer.application.port.in.RegisterCustomerUseCase;
import io.github.ucankucuk.saga.customer.application.port.in.RegisterCustomerUseCase.RegisterCustomerCommand;
import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.EmailAddress;
import io.github.ucankucuk.saga.customer.domain.Money;
import io.github.ucankucuk.saga.customer.domain.PostalAddress;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.health.v1.HealthCheckRequest;
import io.grpc.health.v1.HealthCheckResponse.ServingStatus;
import io.grpc.health.v1.HealthGrpc;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Acceptance tests for the saga.customer.v1.CustomerService gRPC API over a real channel. */
@SpringBootTest
@Import({TestcontainersConfiguration.class, GrpcServerPortListener.class})
class CustomerGrpcServiceTests {

    @Autowired
    private GrpcServerPortListener grpcServer;

    @Autowired
    private RegisterCustomerUseCase registerCustomer;

    @Autowired
    private ChangeCustomerStatusUseCase changeStatus;

    private ManagedChannel channel;
    private CustomerServiceBlockingStub customers;

    @BeforeEach
    void openChannel() {
        channel = ManagedChannelBuilder.forAddress("localhost", grpcServer.port())
                .usePlaintext()
                .build();
        customers = CustomerServiceGrpc.newBlockingStub(channel).withDeadlineAfter(5, TimeUnit.SECONDS);
    }

    @AfterEach
    void closeChannel() throws InterruptedException {
        channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }

    @Test
    void serverReportsServing() {
        var response = HealthGrpc.newBlockingStub(channel)
                .withDeadlineAfter(5, TimeUnit.SECONDS)
                .check(HealthCheckRequest.getDefaultInstance());

        assertThat(response.getStatus()).isEqualTo(ServingStatus.SERVING);
    }

    @Test
    void returnsTheCustomer() {
        var customer = register();

        var found = customers.getCustomer(request(customer.id().toString())).getCustomer();

        assertThat(found.getCustomerId()).isEqualTo(customer.id().toString());
        assertThat(found.getFullName()).isEqualTo("Ada Lovelace");
        assertThat(found.getEmail()).isEqualTo(customer.email().value());
        assertThat(found.getShippingAddress().getRecipient()).isEqualTo("Ada Lovelace");
        assertThat(found.getShippingAddress().getStreet()).isEqualTo("Bağdat Cd. 1");
        assertThat(found.getShippingAddress().getCity()).isEqualTo("İstanbul");
        assertThat(found.getShippingAddress().getPostalCode()).isEqualTo("34710");
        assertThat(found.getShippingAddress().getCountryCode()).isEqualTo("TR");
        assertThat(found.getAvailableCredit().getCurrencyCode()).isEqualTo("TRY");
        assertThat(found.getAvailableCredit().getAmountMinor()).isEqualTo(500_000);
        assertThat(found.getStatus()).isEqualTo(CustomerStatus.CUSTOMER_STATUS_ACTIVE);
    }

    @Test
    void reportsBlockedCustomers() {
        var customer = register();
        changeStatus.block(customer.id());

        var found = customers.getCustomer(request(customer.id().toString())).getCustomer();

        assertThat(found.getStatus()).isEqualTo(CustomerStatus.CUSTOMER_STATUS_BLOCKED);
    }

    @Test
    void unknownCustomerIsNotFound() {
        var request = request(UUID.randomUUID().toString());

        assertThatExceptionOfType(StatusRuntimeException.class)
                .isThrownBy(() -> customers.getCustomer(request))
                .extracting(e -> e.getStatus().getCode())
                .isEqualTo(Status.Code.NOT_FOUND);
    }

    @Test
    void rejectsIdsThatAreNotUuids() {
        var request = request("not-a-uuid");

        assertThatExceptionOfType(StatusRuntimeException.class)
                .isThrownBy(() -> customers.getCustomer(request))
                .extracting(e -> e.getStatus().getCode())
                .isEqualTo(Status.Code.INVALID_ARGUMENT);
    }

    private Customer register() {
        return registerCustomer.registerCustomer(new RegisterCustomerCommand(
                "Ada Lovelace",
                new EmailAddress("user-" + UUID.randomUUID() + "@example.com"),
                new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR"),
                Money.of("5000", "TRY")));
    }

    private static GetCustomerRequest request(String customerId) {
        return GetCustomerRequest.newBuilder().setCustomerId(customerId).build();
    }
}
