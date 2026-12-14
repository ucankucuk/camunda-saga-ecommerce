package io.github.ucankucuk.saga.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

    private static final Sku SKU = new Sku("TSHIRT-RED-M");
    private static final Money PRICE = Money.of("19.99", "EUR");

    @Test
    void newProductsAreActiveAndGetAnId() {
        var product = Product.create(SKU, "Red T-Shirt (M)", PRICE);

        assertThat(product.id()).isNotNull();
        assertThat(product.sku()).isEqualTo(SKU);
        assertThat(product.name()).isEqualTo("Red T-Shirt (M)");
        assertThat(product.price()).isEqualTo(PRICE);
        assertThat(product.isActive()).isTrue();
    }

    @Test
    void everyNewProductGetsADifferentId() {
        assertThat(Product.create(SKU, "A", PRICE).id())
                .isNotEqualTo(Product.create(SKU, "A", PRICE).id());
    }

    @Test
    void trimsTheName() {
        assertThat(Product.create(SKU, "  Red T-Shirt  ", PRICE).name()).isEqualTo("Red T-Shirt");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsABlankName(String name) {
        assertThatIllegalArgumentException().isThrownBy(() -> Product.create(SKU, name, PRICE));
    }

    @Test
    void rejectsANameLongerThan200Characters() {
        assertThatIllegalArgumentException().isThrownBy(() -> Product.create(SKU, "x".repeat(201), PRICE));
    }

    @Test
    void changesThePrice() {
        var product = Product.create(SKU, "Red T-Shirt", PRICE);

        product.changePrice(Money.of("24.90", "EUR"));

        assertThat(product.price()).isEqualTo(Money.of("24.90", "EUR"));
    }

    @Test
    void doesNotAllowChangingTheCurrency() {
        var product = Product.create(SKU, "Red T-Shirt", PRICE);

        assertThatIllegalArgumentException().isThrownBy(() -> product.changePrice(Money.of("700", "TRY")));
    }

    @Test
    void canBeDeactivatedAndActivatedAgain() {
        var product = Product.create(SKU, "Red T-Shirt", PRICE);

        product.deactivate();
        assertThat(product.isActive()).isFalse();

        product.activate();
        assertThat(product.isActive()).isTrue();
    }

    @Test
    void restoresStoredState() {
        var id = ProductId.newId();

        var product = Product.restore(id, SKU, "Red T-Shirt", PRICE, false);

        assertThat(product.id()).isEqualTo(id);
        assertThat(product.isActive()).isFalse();
    }
}
