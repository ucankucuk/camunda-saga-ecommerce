package io.github.ucankucuk.saga.catalog.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.catalog.TestcontainersConfiguration;
import io.github.ucankucuk.saga.catalog.application.port.out.ProductRepository;
import io.github.ucankucuk.saga.catalog.domain.Money;
import io.github.ucankucuk.saga.catalog.domain.Product;
import io.github.ucankucuk.saga.catalog.domain.Sku;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Checks that the persistence adapter stores and restores the whole aggregate. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ProductPersistenceAdapterTests {

    @Autowired
    private ProductRepository products;

    @Test
    void savesAndRestoresAProduct() {
        var product = Product.create(new Sku("DB-" + suffix()), "Lamp", Money.of("49.00", "EUR"));

        products.save(product);

        assertThat(products.findById(product.id()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(product);
        assertThat(products.existsBySku(product.sku())).isTrue();
    }

    @Test
    void savesChangesToAnExistingProduct() {
        var product = products.save(Product.create(new Sku("DB-" + suffix()), "Lamp", Money.of("49.00", "EUR")));

        product.changePrice(Money.of("39.90", "EUR"));
        product.deactivate();
        products.save(product);

        var stored = products.findById(product.id()).orElseThrow();
        assertThat(stored.price()).isEqualTo(Money.of("39.90", "EUR"));
        assertThat(stored.isActive()).isFalse();
    }

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
