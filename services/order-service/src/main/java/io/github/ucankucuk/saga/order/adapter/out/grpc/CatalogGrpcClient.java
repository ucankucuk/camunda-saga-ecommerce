package io.github.ucankucuk.saga.order.adapter.out.grpc;

import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc.CatalogServiceBlockingStub;
import io.github.ucankucuk.saga.contracts.catalog.v1.GetProductsRequest;
import io.github.ucankucuk.saga.order.application.port.out.ProductCatalog;
import io.github.ucankucuk.saga.order.domain.Money;
import io.github.ucankucuk.saga.order.domain.ProductId;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Outbound adapter: reads products from catalog-service over gRPC ({@code saga.catalog.v1}). */
@Component
class CatalogGrpcClient implements ProductCatalog {

    private static final String DEPENDENCY = "catalog-service";

    private final CatalogServiceBlockingStub stub;
    private final Duration deadline;

    CatalogGrpcClient(CatalogServiceBlockingStub stub, @Value("${order.clients.catalog.deadline}") Duration deadline) {
        this.stub = stub;
        this.deadline = deadline;
    }

    @Override
    public CatalogLookup findProducts(Set<ProductId> ids) {
        var request = GetProductsRequest.newBuilder()
                .addAllProductIds(ids.stream().map(ProductId::toString).toList())
                .build();
        try {
            // A deadline is per call, so it is set on a fresh stub each time.
            var response = stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .getProducts(request);
            var found = response.getProductsList().stream()
                    .map(CatalogGrpcClient::toProduct)
                    .collect(Collectors.toMap(Product::id, Function.identity()));
            var missing = response.getMissingProductIdsList().stream()
                    .map(ProductId::of)
                    .collect(Collectors.toSet());
            return new CatalogLookup(found, missing);
        } catch (StatusRuntimeException e) {
            throw GrpcErrors.translate(DEPENDENCY, e);
        }
    }

    private static Product toProduct(io.github.ucankucuk.saga.contracts.catalog.v1.Product product) {
        var price = product.getUnitPrice();
        return new Product(
                ProductId.of(product.getProductId()),
                product.getSku(),
                product.getName(),
                Money.ofMinorUnits(price.getAmountMinor(), price.getCurrencyCode()),
                product.getActive());
    }
}
