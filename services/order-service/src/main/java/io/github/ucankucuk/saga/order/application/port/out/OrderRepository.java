package io.github.ucankucuk.saga.order.application.port.out;

import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.IdempotencyKey;
import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderId;
import java.util.List;
import java.util.Optional;

/** Storage of orders, implemented by a persistence adapter. */
public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(OrderId id);

    Optional<Order> findByIdempotencyKey(IdempotencyKey key);

    List<Order> findByCustomerId(CustomerId customerId);
}
