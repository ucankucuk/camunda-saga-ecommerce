package io.github.ucankucuk.saga.order.application.port.in;

import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderId;
import java.util.List;

/** Reads orders. */
public interface FindOrderQuery {

    /** Returns the order or throws {@code OrderNotFoundException}. */
    Order getOrder(OrderId id);

    List<Order> findByCustomer(CustomerId customerId);
}
