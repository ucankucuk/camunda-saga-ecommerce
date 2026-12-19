package io.github.ucankucuk.saga.catalog.application.port.in;

import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.ProductId;
import java.util.Collection;
import java.util.List;

/** Reads products from the catalog. */
public interface FindProductsQuery {

    /** Returns the product or throws {@code ProductNotFoundException}. */
    Product getProduct(ProductId id);

    /** Returns the products that exist; unknown IDs are skipped. */
    List<Product> findProducts(Collection<ProductId> ids);
}
