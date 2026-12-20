package io.github.ucankucuk.saga.inventory.application.port.in;

import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.StockItem;

/** Reads stock items. */
public interface FindStockItemQuery {

    /** Returns the stock item or throws {@code StockItemNotFoundException}. */
    StockItem getStockItem(ProductId productId);
}
