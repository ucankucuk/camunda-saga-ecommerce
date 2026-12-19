package io.github.ucankucuk.saga.catalog.application;

import io.github.ucankucuk.saga.catalog.domain.Sku;

/** Thrown when a product with the same SKU already exists. */
public class DuplicateSkuException extends RuntimeException {

    public DuplicateSkuException(Sku sku) {
        super("A product with SKU " + sku.value() + " already exists");
    }
}
