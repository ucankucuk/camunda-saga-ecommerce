package io.github.ucankucuk.saga.order.domain;

import java.util.Objects;

/**
 * One product of an order. Name, SKU and price are copied from the catalog when the order is placed,
 * so a later price change in the catalog does not change orders that already exist.
 */
public record OrderLine(ProductId productId, String sku, String productName, Money unitPrice, int quantity) {

    public OrderLine {
        Objects.requireNonNull(productId, "product id must not be null");
        Objects.requireNonNull(unitPrice, "unit price must not be null");
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("sku must not be blank");
        }
        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException("product name must not be blank");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1: " + quantity);
        }
    }

    public Money lineTotal() {
        return unitPrice.times(quantity);
    }
}
