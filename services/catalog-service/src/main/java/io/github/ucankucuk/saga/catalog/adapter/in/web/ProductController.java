package io.github.ucankucuk.saga.catalog.adapter.in.web;

import io.github.ucankucuk.saga.catalog.application.port.in.CreateProductUseCase;
import io.github.ucankucuk.saga.catalog.application.port.in.CreateProductUseCase.CreateProductCommand;
import io.github.ucankucuk.saga.catalog.application.port.in.FindProductsQuery;
import io.github.ucankucuk.saga.catalog.domain.Money;
import io.github.ucankucuk.saga.catalog.domain.ProductId;
import io.github.ucankucuk.saga.catalog.domain.Sku;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
class ProductController {

    private final CreateProductUseCase createProduct;
    private final FindProductsQuery findProducts;

    ProductController(CreateProductUseCase createProduct, FindProductsQuery findProducts) {
        this.createProduct = createProduct;
        this.findProducts = findProducts;
    }

    @PostMapping
    ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        var product = createProduct.createProduct(new CreateProductCommand(
                new Sku(request.sku()),
                request.name(),
                Money.of(request.price().amount(), request.price().currency())));
        return ResponseEntity.created(URI.create("/api/products/" + product.id()))
                .body(ProductResponse.from(product));
    }

    @GetMapping("/{id}")
    ProductResponse get(@PathVariable String id) {
        return ProductResponse.from(findProducts.getProduct(ProductId.of(id)));
    }

    @GetMapping
    List<ProductResponse> list(@RequestParam List<String> ids) {
        return findProducts.findProducts(ids.stream().map(ProductId::of).toList()).stream()
                .map(ProductResponse::from)
                .toList();
    }
}
