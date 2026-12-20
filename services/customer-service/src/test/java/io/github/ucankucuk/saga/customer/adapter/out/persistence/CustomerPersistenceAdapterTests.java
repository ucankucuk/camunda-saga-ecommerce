package io.github.ucankucuk.saga.customer.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.customer.TestcontainersConfiguration;
import io.github.ucankucuk.saga.customer.application.port.out.CustomerRepository;
import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerStatus;
import io.github.ucankucuk.saga.customer.domain.EmailAddress;
import io.github.ucankucuk.saga.customer.domain.Money;
import io.github.ucankucuk.saga.customer.domain.PostalAddress;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Checks that the persistence adapter stores and restores the whole aggregate. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CustomerPersistenceAdapterTests {

    private static final PostalAddress ADDRESS =
            new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR");

    @Autowired
    private CustomerRepository customers;

    @Test
    void savesAndRestoresACustomer() {
        var customer = Customer.register("Ada Lovelace", uniqueEmail(), ADDRESS, Money.of("5000", "TRY"));

        customers.save(customer);

        assertThat(customers.findById(customer.id()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(customer);
        assertThat(customers.existsByEmail(customer.email())).isTrue();
    }

    @Test
    void savesChangesToAnExistingCustomer() {
        var customer =
                customers.save(Customer.register("Ada Lovelace", uniqueEmail(), ADDRESS, Money.of("5000", "TRY")));
        var newAddress = new PostalAddress("Ada Lovelace", "Kızılay 5", "Ankara", "06420", "TR");

        customer.changeShippingAddress(newAddress);
        customer.changeCreditLimit(Money.of("7500", "TRY"));
        customer.block();
        customers.save(customer);

        var stored = customers.findById(customer.id()).orElseThrow();
        assertThat(stored.shippingAddress()).isEqualTo(newAddress);
        assertThat(stored.creditLimit()).isEqualTo(Money.of("7500", "TRY"));
        assertThat(stored.status()).isEqualTo(CustomerStatus.BLOCKED);
    }

    private static EmailAddress uniqueEmail() {
        return new EmailAddress("user-" + UUID.randomUUID() + "@example.com");
    }
}
