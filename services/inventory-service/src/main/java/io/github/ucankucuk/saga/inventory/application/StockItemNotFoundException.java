package io.github.ucankucuk.saga.inventory.application;

import io.github.ucankucuk.saga.inventory.domain.ProductId;

/** Thrown when no stock is tracked for a product. */
public class StockItemNotFoundException extends RuntimeException {

    public StockItemNotFoundException(ProductId productId) {
        super("No stock item for product " + productId);
    }
}
