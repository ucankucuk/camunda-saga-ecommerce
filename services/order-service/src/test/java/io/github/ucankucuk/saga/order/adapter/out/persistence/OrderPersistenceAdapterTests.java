package io.github.ucankucuk.saga.order.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.order.TestcontainersConfiguration;
import io.github.ucankucuk.saga.order.application.port.out.OrderRepository;
import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.IdempotencyKey;
import io.github.ucankucuk.saga.order.domain.Money;
import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderLine;
import io.github.ucankucuk.saga.order.domain.OrderStatus;
import io.github.ucankucuk.saga.order.domain.PostalAddress;
import io.github.ucankucuk.saga.order.domain.ProductId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Checks that the persistence adapter stores and restores the whole aggregate, lines included. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderPersistenceAdapterTests {

    private static final PostalAddress ADDRESS =
            new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR");

    @Autowired
    private OrderRepository orders;

    private static Order newOrder(CustomerId customer) {
        return Order.place(
                new IdempotencyKey(UUID.randomUUID().toString()),
                customer,
                ADDRESS,
                List.of(
                        new OrderLine(ProductId.newId(), "KB-1", "Keyboard", Money.of("1299.90", "TRY"), 1),
                        new OrderLine(ProductId.newId(), "MS-1", "Mouse", Money.of("250", "TRY"), 2)));
    }

    @Test
    void savesAndRestoresAnOrderWithItsLinesInOrder() {
        var order = newOrder(CustomerId.newId());

        orders.save(order);

        assertThat(orders.findById(order.id())).get().usingRecursiveComparison().isEqualTo(order);
        assertThat(orders.findByIdempotencyKey(order.idempotencyKey()))
                .get()
                .extracting(Order::id)
                .isEqualTo(order.id());
    }

    @Test
    void savesTheRejectionWithItsReason() {
        var order = orders.save(newOrder(CustomerId.newId()));

        order.reject("out of stock");
        orders.save(order);

        var stored = orders.findById(order.id()).orElseThrow();
        assertThat(stored.status()).isEqualTo(OrderStatus.REJECTED);
        assertThat(stored.rejectionReason()).contains("out of stock");
    }

    @Test
    void findsTheOrdersOfACustomer() {
        var customer = CustomerId.newId();
        var first = orders.save(newOrder(customer));
        var second = orders.save(newOrder(customer));
        orders.save(newOrder(CustomerId.newId()));

        assertThat(orders.findByCustomerId(customer))
                .extracting(Order::id)
                .containsExactlyInAnyOrder(first.id(), second.id());
    }
}
