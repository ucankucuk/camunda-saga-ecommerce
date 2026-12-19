package io.github.ucankucuk.saga.catalog.adapter.in.grpc;

import io.github.ucankucuk.saga.catalog.application.port.in.FindProductsQuery;
import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.ProductId;
import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc;
import io.github.ucankucuk.saga.contracts.catalog.v1.GetProductsRequest;
import io.github.ucankucuk.saga.contracts.catalog.v1.GetProductsResponse;
import io.github.ucankucuk.saga.contracts.common.v1.Money;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.grpc.server.service.GrpcService;

/** Inbound gRPC adapter for the {@code saga.catalog.v1.CatalogService} contract (ADR-0008). */
@GrpcService
public class CatalogGrpcService extends CatalogServiceGrpc.CatalogServiceImplBase {

    private final FindProductsQuery findProducts;

    public CatalogGrpcService(FindProductsQuery findProducts) {
        this.findProducts = findProducts;
    }

    @Override
    public void getProducts(GetProductsRequest request, StreamObserver<GetProductsResponse> responseObserver) {
        List<ProductId> ids;
        try {
            ids = request.getProductIdsList().stream().map(ProductId::of).toList();
        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("product_ids must be UUIDs")
                    .asRuntimeException());
            return;
        }

        var products = findProducts.findProducts(ids);
        Set<ProductId> found = products.stream().map(Product::id).collect(Collectors.toSet());

        responseObserver.onNext(GetProductsResponse.newBuilder()
                .addAllProducts(
                        products.stream().map(CatalogGrpcService::toProto).toList())
                .addAllMissingProductIds(ids.stream()
                        .filter(id -> !found.contains(id))
                        .map(ProductId::toString)
                        .toList())
                .build());
        responseObserver.onCompleted();
    }

    private static io.github.ucankucuk.saga.contracts.catalog.v1.Product toProto(Product product) {
        return io.github.ucankucuk.saga.contracts.catalog.v1.Product.newBuilder()
                .setProductId(product.id().toString())
                .setSku(product.sku().value())
                .setName(product.name())
                .setUnitPrice(Money.newBuilder()
                        .setCurrencyCode(product.price().currency().getCurrencyCode())
                        .setAmountMinor(product.price().toMinorUnits()))
                .setActive(product.isActive())
                .build();
    }
}
