package io.github.ucankucuk.saga.inventory.application.port.out;

import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.StockItem;
import java.util.Optional;

/** Storage of stock items, implemented by a persistence adapter. */
public interface StockItemRepository {

    StockItem save(StockItem stockItem);

    Optional<StockItem> findById(ProductId productId);

    boolean existsById(ProductId productId);
}
