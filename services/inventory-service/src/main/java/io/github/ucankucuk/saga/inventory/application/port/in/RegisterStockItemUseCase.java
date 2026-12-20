package io.github.ucankucuk.saga.inventory.application.port.in;

import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.StockItem;

/** Starts tracking the stock of a product. */
public interface RegisterStockItemUseCase {

    StockItem registerStockItem(ProductId productId, int initialQuantity);
}
