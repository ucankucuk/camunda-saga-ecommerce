package io.github.ucankucuk.saga.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CustomerTest {

    private static final EmailAddress EMAIL = new EmailAddress("ada@example.com");
    private static final PostalAddress ADDRESS =
            new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR");
    private static final Money CREDIT_LIMIT = Money.of("5000.00", "TRY");

    @Test
    void newCustomersAreActiveAndGetAnId() {
        var customer = Customer.register("Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT);

        assertThat(customer.id()).isNotNull();
        assertThat(customer.fullName()).isEqualTo("Ada Lovelace");
        assertThat(customer.email()).isEqualTo(EMAIL);
        assertThat(customer.shippingAddress()).isEqualTo(ADDRESS);
        assertThat(customer.creditLimit()).isEqualTo(CREDIT_LIMIT);
        assertThat(customer.status()).isEqualTo(CustomerStatus.ACTIVE);
        assertThat(customer.isActive()).isTrue();
    }

    @Test
    void everyNewCustomerGetsADifferentId() {
        assertThat(Customer.register("A", EMAIL, ADDRESS, CREDIT_LIMIT).id())
                .isNotEqualTo(
                        Customer.register("A", EMAIL, ADDRESS, CREDIT_LIMIT).id());
    }

    @Test
    void stripsTheFullName() {
        assertThat(Customer.register("  Ada Lovelace ", EMAIL, ADDRESS, CREDIT_LIMIT)
                        .fullName())
                .isEqualTo("Ada Lovelace");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsABlankFullName(String fullName) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Customer.register(fullName, EMAIL, ADDRESS, CREDIT_LIMIT));
    }

    @Test
    void rejectsAFullNameLongerThan200Characters() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Customer.register("x".repeat(201), EMAIL, ADDRESS, CREDIT_LIMIT));
    }

    @Test
    void canBeBlockedAndUnblocked() {
        var customer = Customer.register("Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT);

        customer.block();
        assertThat(customer.status()).isEqualTo(CustomerStatus.BLOCKED);
        assertThat(customer.isActive()).isFalse();

        customer.unblock();
        assertThat(customer.status()).isEqualTo(CustomerStatus.ACTIVE);
    }

    @Test
    void blockingIsIdempotent() {
        var customer = Customer.register("Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT);

        customer.block();
        customer.block();

        assertThat(customer.status()).isEqualTo(CustomerStatus.BLOCKED);
    }

    @Test
    void movesToANewShippingAddress() {
        var customer = Customer.register("Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT);
        var newAddress = new PostalAddress("Ada Lovelace", "Kızılay 5", "Ankara", "06420", "TR");

        customer.changeShippingAddress(newAddress);

        assertThat(customer.shippingAddress()).isEqualTo(newAddress);
    }

    @Test
    void changesTheCreditLimitInTheSameCurrency() {
        var customer = Customer.register("Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT);

        customer.changeCreditLimit(Money.of("7500", "TRY"));

        assertThat(customer.creditLimit()).isEqualTo(Money.of("7500.00", "TRY"));
    }

    @Test
    void doesNotAllowChangingTheCreditLimitCurrency() {
        var customer = Customer.register("Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT);

        assertThatIllegalArgumentException().isThrownBy(() -> customer.changeCreditLimit(Money.of("100", "EUR")));
    }

    @Test
    void restoresStoredState() {
        var id = CustomerId.newId();

        var customer = Customer.restore(id, "Ada Lovelace", EMAIL, ADDRESS, CREDIT_LIMIT, CustomerStatus.BLOCKED);

        assertThat(customer.id()).isEqualTo(id);
        assertThat(customer.status()).isEqualTo(CustomerStatus.BLOCKED);
    }
}
