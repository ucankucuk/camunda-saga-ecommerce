package io.github.ucankucuk.saga.order.application;

import io.github.ucankucuk.saga.order.application.OrderPlacementRejectedException.Reason;
import io.github.ucankucuk.saga.order.application.port.in.FindOrderQuery;
import io.github.ucankucuk.saga.order.application.port.in.OrderOutcomeUseCase;
import io.github.ucankucuk.saga.order.application.port.in.PlaceOrderUseCase;
import io.github.ucankucuk.saga.order.application.port.out.CustomerDirectory;
import io.github.ucankucuk.saga.order.application.port.out.OrderRepository;
import io.github.ucankucuk.saga.order.application.port.out.ProductCatalog;
import io.github.ucankucuk.saga.order.application.port.out.ProductCatalog.Product;
import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderId;
import io.github.ucankucuk.saga.order.domain.OrderLine;
import io.github.ucankucuk.saga.order.domain.ProductId;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Placing an order calls two other services, so {@link #placeOrder} deliberately runs without a
 * surrounding database transaction: no connection is held while we wait on the network. The single
 * {@code save} at the end is a transaction of its own.
 */
@Service
class OrderService implements PlaceOrderUseCase, OrderOutcomeUseCase, FindOrderQuery {

    private final OrderRepository orders;
    private final CustomerDirectory customers;
    private final ProductCatalog catalog;

    OrderService(OrderRepository orders, CustomerDirectory customers, ProductCatalog catalog) {
        this.orders = orders;
        this.customers = customers;
        this.catalog = catalog;
    }

    @Override
    public PlacementResult placeOrder(PlaceOrderCommand command) {
        var existing = orders.findByIdempotencyKey(command.idempotencyKey());
        if (existing.isPresent()) {
            if (!existing.get().isSameRequest(command.customerId(), command.quantities())) {
                throw new ConflictingOrderException(existing.get());
            }
            return new PlacementResult(existing.get(), false);
        }

        var customer = customers
                .findCustomer(command.customerId())
                .orElseThrow(() -> new OrderPlacementRejectedException(
                        Reason.UNKNOWN_CUSTOMER, "Customer " + command.customerId() + " does not exist"));
        if (!customer.active()) {
            throw new OrderPlacementRejectedException(
                    Reason.CUSTOMER_BLOCKED, "Customer " + command.customerId() + " is blocked");
        }

        var lookup = catalog.findProducts(command.quantities().keySet());
        if (!lookup.missing().isEmpty()) {
            throw new OrderPlacementRejectedException(
                    Reason.UNKNOWN_PRODUCTS, "Some products do not exist", sorted(lookup.missing()));
        }
        var inactive = lookup.found().values().stream()
                .filter(product -> !product.active())
                .map(Product::id)
                .toList();
        if (!inactive.isEmpty()) {
            throw new OrderPlacementRejectedException(
                    Reason.INACTIVE_PRODUCTS, "Some products cannot be ordered", sorted(inactive));
        }
        if (lookup.found().values().stream()
                        .map(product -> product.unitPrice().currency())
                        .distinct()
                        .count()
                > 1) {
            throw new OrderPlacementRejectedException(
                    Reason.MIXED_CURRENCIES, "The products are priced in different currencies");
        }

        var lines = command.quantities().entrySet().stream()
                .map(entry -> toLine(lookup.found().get(entry.getKey()), entry.getValue()))
                .toList();
        var address = command.shippingAddress().orElse(customer.shippingAddress());
        var order = Order.place(command.idempotencyKey(), command.customerId(), address, lines);
        return new PlacementResult(orders.save(order), true);
    }

    @Override
    @Transactional
    public Order confirm(OrderId id) {
        return change(id, Order::confirm);
    }

    @Override
    @Transactional
    public Order reject(OrderId id, String reason) {
        return change(id, order -> order.reject(reason));
    }

    @Override
    @Transactional(readOnly = true)
    public Order getOrder(OrderId id) {
        return load(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> findByCustomer(CustomerId customerId) {
        return orders.findByCustomerId(customerId);
    }

    /** The price comes from the catalog, never from the client. */
    private static OrderLine toLine(Product product, int quantity) {
        return new OrderLine(product.id(), product.sku(), product.name(), product.unitPrice(), quantity);
    }

    private static List<String> sorted(Collection<ProductId> ids) {
        return ids.stream().map(ProductId::toString).sorted().toList();
    }

    private Order change(OrderId id, Consumer<Order> action) {
        var order = load(id);
        action.accept(order);
        return orders.save(order);
    }

    private Order load(OrderId id) {
        return orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
