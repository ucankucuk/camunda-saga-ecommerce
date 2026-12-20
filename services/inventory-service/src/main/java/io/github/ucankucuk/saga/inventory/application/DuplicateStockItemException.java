package io.github.ucankucuk.saga.inventory.application;

import io.github.ucankucuk.saga.inventory.domain.ProductId;

/** Thrown when stock is already tracked for a product. */
public class DuplicateStockItemException extends RuntimeException {

    public DuplicateStockItemException(ProductId productId) {
        super("Stock is already tracked for product " + productId);
    }
}
