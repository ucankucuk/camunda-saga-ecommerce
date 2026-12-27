package io.github.ucankucuk.saga.order.adapter.out.persistence;

import io.github.ucankucuk.saga.order.application.port.out.OrderRepository;
import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.IdempotencyKey;
import io.github.ucankucuk.saga.order.domain.Money;
import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderId;
import io.github.ucankucuk.saga.order.domain.OrderLine;
import io.github.ucankucuk.saga.order.domain.PostalAddress;
import io.github.ucankucuk.saga.order.domain.ProductId;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class OrderPersistenceAdapter implements OrderRepository {

    private final OrderJpaRepository jpa;

    OrderPersistenceAdapter(OrderJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Order save(Order order) {
        var reason = order.rejectionReason().orElse(null);
        var entity = jpa.findById(order.id().value())
                .map(existing -> {
                    existing.update(order.status(), reason);
                    return existing;
                })
                .orElseGet(() -> toEntity(order));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return jpa.findById(id.value()).map(OrderPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Order> findByIdempotencyKey(IdempotencyKey key) {
        return jpa.findByIdempotencyKey(key.value()).map(OrderPersistenceAdapter::toDomain);
    }

    @Override
    public List<Order> findByCustomerId(CustomerId customerId) {
        return jpa.findByCustomerId(customerId.value()).stream()
                .map(OrderPersistenceAdapter::toDomain)
                .toList();
    }

    private static OrderJpaEntity toEntity(Order order) {
        var address = order.shippingAddress();
        var lines = order.lines().stream()
                .map(line -> new OrderLineEmbeddable(
                        line.productId().value(),
                        line.sku(),
                        line.productName(),
                        line.unitPrice().amount(),
                        line.unitPrice().currency().getCurrencyCode(),
                        line.quantity()))
                .toList();
        return new OrderJpaEntity(
                order.id().value(),
                order.idempotencyKey().value(),
                order.customerId().value(),
                new ShippingAddressEmbeddable(
                        address.recipient(),
                        address.street(),
                        address.city(),
                        address.postalCode(),
                        address.countryCode()),
                lines,
                order.status(),
                order.rejectionReason().orElse(null));
    }

    private static Order toDomain(OrderJpaEntity entity) {
        var address = entity.getShippingAddress();
        var lines = entity.getLines().stream()
                .map(line -> new OrderLine(
                        new ProductId(line.getProductId()),
                        line.getSku(),
                        line.getProductName(),
                        new Money(
                                line.getUnitPriceAmount().stripTrailingZeros(),
                                Currency.getInstance(line.getUnitPriceCurrency())),
                        line.getQuantity()))
                .toList();
        return Order.restore(
                new OrderId(entity.getId()),
                new IdempotencyKey(entity.getIdempotencyKey()),
                new CustomerId(entity.getCustomerId()),
                new PostalAddress(
                        address.getRecipient(),
                        address.getStreet(),
                        address.getCity(),
                        address.getPostalCode(),
                        address.getCountryCode()),
                lines,
                entity.getStatus(),
                entity.getRejectionReason());
    }
}
