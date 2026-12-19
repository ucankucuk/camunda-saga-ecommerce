package io.github.ucankucuk.saga.catalog.adapter.out.persistence;

import io.github.ucankucuk.saga.catalog.application.port.out.ProductRepository;
import io.github.ucankucuk.saga.catalog.domain.Money;
import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.ProductId;
import io.github.ucankucuk.saga.catalog.domain.Sku;
import java.util.Collection;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class ProductPersistenceAdapter implements ProductRepository {

    private final ProductJpaRepository jpa;

    ProductPersistenceAdapter(ProductJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Product save(Product product) {
        var entity = jpa.findById(product.id().value())
                .map(existing -> {
                    existing.update(product.name(), product.price().amount(), product.isActive());
                    return existing;
                })
                .orElseGet(() -> toEntity(product));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return jpa.findById(id.value()).map(ProductPersistenceAdapter::toDomain);
    }

    @Override
    public List<Product> findAllById(Collection<ProductId> ids) {
        return jpa.findAllById(ids.stream().map(ProductId::value).toList()).stream()
                .map(ProductPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsBySku(Sku sku) {
        return jpa.existsBySku(sku.value());
    }

    private static ProductJpaEntity toEntity(Product product) {
        return new ProductJpaEntity(
                product.id().value(),
                product.sku().value(),
                product.name(),
                product.price().amount(),
                product.price().currency().getCurrencyCode(),
                product.isActive());
    }

    private static Product toDomain(ProductJpaEntity entity) {
        var currency = Currency.getInstance(entity.getCurrency());
        var amount = entity.getPriceAmount().setScale(currency.getDefaultFractionDigits());
        return Product.restore(
                new ProductId(entity.getId()),
                new Sku(entity.getSku()),
                entity.getName(),
                new Money(amount, currency),
                entity.isActive());
    }
}
