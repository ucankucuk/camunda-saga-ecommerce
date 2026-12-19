package io.github.ucankucuk.saga.catalog.adapter.in.web;

import io.github.ucankucuk.saga.catalog.domain.Product;

record ProductResponse(String id, String sku, String name, MoneyDto price, boolean active) {

    static ProductResponse from(Product product) {
        return new ProductResponse(
                product.id().toString(),
                product.sku().value(),
                product.name(),
                MoneyDto.from(product.price()),
                product.isActive());
    }
}
