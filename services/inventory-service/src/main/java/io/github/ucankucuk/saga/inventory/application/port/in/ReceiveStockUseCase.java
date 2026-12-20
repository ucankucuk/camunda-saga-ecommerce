package io.github.ucankucuk.saga.inventory.application.port.in;

import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.StockItem;

/** Books goods that arrived at the warehouse. */
public interface ReceiveStockUseCase {

    StockItem receiveStock(ProductId productId, int quantity);
}
