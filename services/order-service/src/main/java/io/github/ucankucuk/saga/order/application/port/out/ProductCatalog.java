package io.github.ucankucuk.saga.order.application.port.out;

import io.github.ucankucuk.saga.order.domain.Money;
import io.github.ucankucuk.saga.order.domain.ProductId;
import java.util.Map;
import java.util.Set;

/**
 * The product catalog, owned by catalog-service. Implemented by a gRPC client adapter.
 *
 * <p>Throws {@code DependencyUnavailableException} when the catalog does not answer in time.
 */
public interface ProductCatalog {

    CatalogLookup findProducts(Set<ProductId> ids);

    record Product(ProductId id, String sku, String name, Money unitPrice, boolean active) {}

    /** The products that were found and the ids the catalog does not know. */
    record CatalogLookup(Map<ProductId, Product> found, Set<ProductId> missing) {

        public CatalogLookup {
            found = Map.copyOf(found);
            missing = Set.copyOf(missing);
        }
    }
}
