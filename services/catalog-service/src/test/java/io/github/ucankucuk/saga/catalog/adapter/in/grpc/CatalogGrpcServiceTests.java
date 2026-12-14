package io.github.ucankucuk.saga.catalog.adapter.in.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import io.github.ucankucuk.saga.catalog.GrpcServerPortListener;
import io.github.ucankucuk.saga.catalog.TestcontainersConfiguration;
import io.github.ucankucuk.saga.catalog.application.port.in.CreateProductUseCase;
import io.github.ucankucuk.saga.catalog.application.port.in.CreateProductUseCase.CreateProductCommand;
import io.github.ucankucuk.saga.catalog.domain.Money;
import io.github.ucankucuk.saga.catalog.domain.Sku;
import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc;
import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc.CatalogServiceBlockingStub;
import io.github.ucankucuk.saga.contracts.catalog.v1.GetProductsRequest;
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

/** Acceptance tests for the saga.catalog.v1.CatalogService gRPC API over a real channel. */
@SpringBootTest
@Import({TestcontainersConfiguration.class, GrpcServerPortListener.class})
class CatalogGrpcServiceTests {

    @Autowired
    private GrpcServerPortListener grpcServer;

    @Autowired
    private CreateProductUseCase createProduct;

    private ManagedChannel channel;
    private CatalogServiceBlockingStub catalog;

    @BeforeEach
    void openChannel() {
        channel = ManagedChannelBuilder.forAddress("localhost", grpcServer.port())
                .usePlaintext()
                .build();
        catalog = CatalogServiceGrpc.newBlockingStub(channel).withDeadlineAfter(5, TimeUnit.SECONDS);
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
    void returnsKnownProductsAndReportsMissingOnes() {
        var product = createProduct.createProduct(
                new CreateProductCommand(new Sku("GRPC-" + suffix()), "Blue Mug", Money.of("12.50", "EUR")));
        var unknownId = UUID.randomUUID().toString();

        var response = catalog.getProducts(GetProductsRequest.newBuilder()
                .addProductIds(product.id().toString())
                .addProductIds(unknownId)
                .build());

        assertThat(response.getProductsList()).singleElement().satisfies(found -> {
            assertThat(found.getProductId()).isEqualTo(product.id().toString());
            assertThat(found.getSku()).isEqualTo(product.sku().value());
            assertThat(found.getName()).isEqualTo("Blue Mug");
            assertThat(found.getUnitPrice().getCurrencyCode()).isEqualTo("EUR");
            assertThat(found.getUnitPrice().getAmountMinor()).isEqualTo(1250);
            assertThat(found.getActive()).isTrue();
        });
        assertThat(response.getMissingProductIdsList()).containsExactly(unknownId);
    }

    @Test
    void rejectsIdsThatAreNotUuids() {
        var request =
                GetProductsRequest.newBuilder().addProductIds("not-a-uuid").build();

        assertThatExceptionOfType(StatusRuntimeException.class)
                .isThrownBy(() -> catalog.getProducts(request))
                .extracting(e -> e.getStatus().getCode())
                .isEqualTo(Status.Code.INVALID_ARGUMENT);
    }

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
