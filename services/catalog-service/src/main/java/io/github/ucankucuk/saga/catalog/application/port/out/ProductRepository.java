package io.github.ucankucuk.saga.catalog.application.port.out;

import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.ProductId;
import io.github.ucankucuk.saga.catalog.domain.Sku;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Storage of products, implemented by a persistence adapter. */
public interface ProductRepository {

    Product save(Product product);

    Optional<Product> findById(ProductId id);

    List<Product> findAllById(Collection<ProductId> ids);

    boolean existsBySku(Sku sku);
}
