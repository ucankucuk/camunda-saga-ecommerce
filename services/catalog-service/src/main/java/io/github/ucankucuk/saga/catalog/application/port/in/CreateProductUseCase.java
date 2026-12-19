package io.github.ucankucuk.saga.catalog.application.port.in;

import io.github.ucankucuk.saga.catalog.domain.Money;
import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.Sku;

/** Adds a new product to the catalog. */
public interface CreateProductUseCase {

    Product createProduct(CreateProductCommand command);

    record CreateProductCommand(Sku sku, String name, Money price) {}
}
