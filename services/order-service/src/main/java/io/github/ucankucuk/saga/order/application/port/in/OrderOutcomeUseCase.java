package io.github.ucankucuk.saga.order.application.port.in;

import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderId;

/** Records the outcome of the checkout saga. Phase 3 calls this from Camunda job workers. */
public interface OrderOutcomeUseCase {

    Order confirm(OrderId id);

    Order reject(OrderId id, String reason);
}
