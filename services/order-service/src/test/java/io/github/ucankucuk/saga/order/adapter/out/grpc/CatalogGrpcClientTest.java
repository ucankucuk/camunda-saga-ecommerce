package io.github.ucankucuk.saga.order.adapter.out.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc;
import io.github.ucankucuk.saga.order.FakeGrpcServers;
import io.github.ucankucuk.saga.order.application.DependencyUnavailableException;
import io.github.ucankucuk.saga.order.domain.Money;
import io.github.ucankucuk.saga.order.domain.ProductId;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The catalog client against a real gRPC server, without Spring. */
class CatalogGrpcClientTest {

    private ManagedChannel channel;
    private CatalogGrpcClient client;

    @BeforeEach
    void setUp() {
        FakeGrpcServers.reset();
        channel = ManagedChannelBuilder.forAddress("localhost", FakeGrpcServers.port())
                .usePlaintext()
                .build();
        client = new CatalogGrpcClient(CatalogServiceGrpc.newBlockingStub(channel), Duration.ofSeconds(1));
    }

    @AfterEach
    void tearDown() {
        FakeGrpcServers.reset();
        channel.shutdownNow();
    }

    @Test
    void mapsFoundAndMissingProducts() {
        var keyboard = ProductId.of(FakeGrpcServers.product("KB-1", "Keyboard", 129990));
        var unknown = ProductId.newId();

        var lookup = client.findProducts(Set.of(keyboard, unknown));

        assertThat(lookup.missing()).containsExactly(unknown);
        var product = lookup.found().get(keyboard);
        assertThat(product.sku()).isEqualTo("KB-1");
        assertThat(product.unitPrice()).isEqualTo(Money.of("1299.90", "TRY"));
        assertThat(product.active()).isTrue();
    }

    @Test
    void aSlowCatalogRunsIntoTheDeadline() {
        FakeGrpcServers.CATALOG.delay = Duration.ofSeconds(3);
        var ids = Set.of(ProductId.newId());

        assertThatExceptionOfType(DependencyUnavailableException.class)
                .isThrownBy(() -> client.findProducts(ids))
                .withMessageContaining("DEADLINE_EXCEEDED");
    }

    @Test
    void aFailingCatalogIsUnavailable() {
        FakeGrpcServers.CATALOG.failure = Status.UNAVAILABLE;
        var ids = Set.of(ProductId.newId());

        assertThatExceptionOfType(DependencyUnavailableException.class)
                .isThrownBy(() -> client.findProducts(ids))
                .satisfies(e -> assertThat(e.dependency()).isEqualTo("catalog-service"));
    }

    @Test
    void anInvalidArgumentIsOurBugAndNotRetriable() {
        FakeGrpcServers.CATALOG.failure = Status.INVALID_ARGUMENT;
        var ids = Set.of(ProductId.newId());

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> client.findProducts(ids));
    }
}
