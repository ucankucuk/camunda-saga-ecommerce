package io.github.ucankucuk.saga.order.adapter.out.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc;
import io.github.ucankucuk.saga.order.FakeGrpcServers;
import io.github.ucankucuk.saga.order.application.DependencyUnavailableException;
import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.net.ServerSocket;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The customer client against a real gRPC server, without Spring. */
class CustomerGrpcClientTest {

    private ManagedChannel channel;
    private CustomerGrpcClient client;

    @BeforeEach
    void setUp() {
        FakeGrpcServers.reset();
        channel = ManagedChannelBuilder.forAddress("localhost", FakeGrpcServers.port())
                .usePlaintext()
                .build();
        client = new CustomerGrpcClient(CustomerServiceGrpc.newBlockingStub(channel), Duration.ofSeconds(1));
    }

    @AfterEach
    void tearDown() {
        FakeGrpcServers.reset();
        channel.shutdownNow();
    }

    @Test
    void mapsAnActiveCustomer() {
        var id = CustomerId.of(FakeGrpcServers.customer(true));

        var customer = client.findCustomer(id).orElseThrow();

        assertThat(customer.id()).isEqualTo(id);
        assertThat(customer.active()).isTrue();
        assertThat(customer.shippingAddress().city()).isEqualTo("İstanbul");
    }

    @Test
    void mapsABlockedCustomer() {
        var id = CustomerId.of(FakeGrpcServers.customer(false));

        assertThat(client.findCustomer(id)).get().extracting(c -> c.active()).isEqualTo(false);
    }

    @Test
    void notFoundIsAnAnswerNotAFailure() {
        assertThat(client.findCustomer(CustomerId.newId())).isEmpty();
    }

    @Test
    void aSlowCustomerServiceRunsIntoTheDeadline() {
        FakeGrpcServers.CUSTOMERS.delay = Duration.ofSeconds(3);
        var id = CustomerId.newId();

        assertThatExceptionOfType(DependencyUnavailableException.class).isThrownBy(() -> client.findCustomer(id));
    }

    @Test
    void anUnreachableServiceIsUnavailable() throws Exception {
        int freePort;
        try (var socket = new ServerSocket(0)) {
            freePort = socket.getLocalPort();
        }
        var nowhere = ManagedChannelBuilder.forAddress("localhost", freePort)
                .usePlaintext()
                .build();
        var unreachable = new CustomerGrpcClient(CustomerServiceGrpc.newBlockingStub(nowhere), Duration.ofSeconds(1));
        var id = CustomerId.newId();

        try {
            assertThatExceptionOfType(DependencyUnavailableException.class)
                    .isThrownBy(() -> unreachable.findCustomer(id));
        } finally {
            nowhere.shutdownNow();
        }
    }
}
