package io.github.ucankucuk.saga.order;

import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc;
import io.github.ucankucuk.saga.contracts.catalog.v1.GetProductsRequest;
import io.github.ucankucuk.saga.contracts.catalog.v1.GetProductsResponse;
import io.github.ucankucuk.saga.contracts.catalog.v1.Product;
import io.github.ucankucuk.saga.contracts.common.v1.Money;
import io.github.ucankucuk.saga.contracts.common.v1.PostalAddress;
import io.github.ucankucuk.saga.contracts.customer.v1.Customer;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerStatus;
import io.github.ucankucuk.saga.contracts.customer.v1.GetCustomerRequest;
import io.github.ucankucuk.saga.contracts.customer.v1.GetCustomerResponse;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stand-ins for catalog-service and customer-service: real gRPC servers on random ports that answer
 * from in-memory maps. Tests can slow them down or make them fail to check deadlines and error mapping.
 * One instance is shared by all tests of a JVM.
 */
public final class FakeGrpcServers {

    public static final FakeCatalog CATALOG = new FakeCatalog();
    public static final FakeCustomers CUSTOMERS = new FakeCustomers();

    private static final Server SERVER = start();

    private FakeGrpcServers() {}

    private static Server start() {
        try {
            return ServerBuilder.forPort(0)
                    .addService(CATALOG)
                    .addService(CUSTOMERS)
                    .build()
                    .start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static int port() {
        return SERVER.getPort();
    }

    public static String target() {
        return "static://localhost:" + port();
    }

    /** Adds an active product priced in TRY and returns its id. */
    public static String product(String sku, String name, long priceMinor) {
        var id = UUID.randomUUID().toString();
        CATALOG.products.put(
                id,
                Product.newBuilder()
                        .setProductId(id)
                        .setSku(sku)
                        .setName(name)
                        .setUnitPrice(Money.newBuilder().setCurrencyCode("TRY").setAmountMinor(priceMinor))
                        .setActive(true)
                        .build());
        return id;
    }

    public static void deactivate(String productId) {
        CATALOG.products.computeIfPresent(
                productId, (id, product) -> product.toBuilder().setActive(false).build());
    }

    /** Adds a customer and returns its id. */
    public static String customer(boolean active) {
        var id = UUID.randomUUID().toString();
        CUSTOMERS.customers.put(
                id,
                Customer.newBuilder()
                        .setCustomerId(id)
                        .setFullName("Ada Lovelace")
                        .setEmail(id + "@example.com")
                        .setShippingAddress(PostalAddress.newBuilder()
                                .setRecipient("Ada Lovelace")
                                .setStreet("Bağdat Cd. 1")
                                .setCity("İstanbul")
                                .setPostalCode("34710")
                                .setCountryCode("TR"))
                        .setStatus(
                                active ? CustomerStatus.CUSTOMER_STATUS_ACTIVE : CustomerStatus.CUSTOMER_STATUS_BLOCKED)
                        .build());
        return id;
    }

    /** Back to fast, healthy answers. */
    public static void reset() {
        CATALOG.delay = Duration.ZERO;
        CATALOG.failure = null;
        CUSTOMERS.delay = Duration.ZERO;
        CUSTOMERS.failure = null;
    }

    private static void pause(Duration delay) {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static final class FakeCatalog extends CatalogServiceGrpc.CatalogServiceImplBase {

        private final Map<String, Product> products = new ConcurrentHashMap<>();
        public volatile Duration delay = Duration.ZERO;
        public volatile Status failure;

        @Override
        public void getProducts(GetProductsRequest request, StreamObserver<GetProductsResponse> observer) {
            pause(delay);
            if (failure != null) {
                observer.onError(failure.asRuntimeException());
                return;
            }
            var response = GetProductsResponse.newBuilder();
            for (var id : request.getProductIdsList()) {
                var product = products.get(id);
                if (product == null) {
                    response.addMissingProductIds(id);
                } else {
                    response.addProducts(product);
                }
            }
            observer.onNext(response.build());
            observer.onCompleted();
        }
    }

    public static final class FakeCustomers extends CustomerServiceGrpc.CustomerServiceImplBase {

        private final Map<String, Customer> customers = new ConcurrentHashMap<>();
        public volatile Duration delay = Duration.ZERO;
        public volatile Status failure;

        @Override
        public void getCustomer(GetCustomerRequest request, StreamObserver<GetCustomerResponse> observer) {
            pause(delay);
            if (failure != null) {
                observer.onError(failure.asRuntimeException());
                return;
            }
            var customer = customers.get(request.getCustomerId());
            if (customer == null) {
                observer.onError(
                        Status.NOT_FOUND.withDescription("no such customer").asRuntimeException());
                return;
            }
            observer.onNext(
                    GetCustomerResponse.newBuilder().setCustomer(customer).build());
            observer.onCompleted();
        }
    }
}
