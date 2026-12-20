package io.github.ucankucuk.saga.inventory.application.port.in;

import io.github.ucankucuk.saga.inventory.domain.OrderId;
import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.StockItem;

/**
 * Reserves and releases stock for orders. Both operations are idempotent, so that a saga step can be
 * retried safely: in phase 3 they become the "reserve stock" step and its compensation.
 */
public interface StockReservationUseCase {

    StockItem reserve(ReserveStockCommand command);

    void release(ProductId productId, OrderId orderId);

    record ReserveStockCommand(ProductId productId, OrderId orderId, int quantity) {}
}
