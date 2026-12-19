package io.github.ucankucuk.saga.catalog.application;

import io.github.ucankucuk.saga.catalog.domain.ProductId;

/** Thrown when a product does not exist. */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(ProductId id) {
        super("Product " + id + " not found");
    }
}
