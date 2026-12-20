package io.github.ucankucuk.saga.inventory.domain;

import java.util.Objects;
import java.util.UUID;

/** Identity of a product. The product itself belongs to catalog-service; inventory only refers to it. */
public record ProductId(UUID value) {

    public ProductId {
        Objects.requireNonNull(value, "product id must not be null");
    }

    public static ProductId newId() {
        return new ProductId(UUID.randomUUID());
    }

    public static ProductId of(String value) {
        return new ProductId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
