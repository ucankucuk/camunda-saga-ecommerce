package io.github.ucankucuk.saga.catalog.application;

import io.github.ucankucuk.saga.catalog.application.port.in.CreateProductUseCase;
import io.github.ucankucuk.saga.catalog.application.port.in.FindProductsQuery;
import io.github.ucankucuk.saga.catalog.application.port.out.ProductRepository;
import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.ProductId;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ProductService implements CreateProductUseCase, FindProductsQuery {

    private final ProductRepository products;

    ProductService(ProductRepository products) {
        this.products = products;
    }

    @Override
    public Product createProduct(CreateProductCommand command) {
        if (products.existsBySku(command.sku())) {
            throw new DuplicateSkuException(command.sku());
        }
        return products.save(Product.create(command.sku(), command.name(), command.price()));
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProduct(ProductId id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> findProducts(Collection<ProductId> ids) {
        return products.findAllById(ids);
    }
}
