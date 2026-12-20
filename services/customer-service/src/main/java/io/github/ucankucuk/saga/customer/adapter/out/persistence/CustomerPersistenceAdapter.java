package io.github.ucankucuk.saga.customer.adapter.out.persistence;

import io.github.ucankucuk.saga.customer.application.port.out.CustomerRepository;
import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerId;
import io.github.ucankucuk.saga.customer.domain.EmailAddress;
import io.github.ucankucuk.saga.customer.domain.Money;
import io.github.ucankucuk.saga.customer.domain.PostalAddress;
import java.util.Currency;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class CustomerPersistenceAdapter implements CustomerRepository {

    private final CustomerJpaRepository jpa;

    CustomerPersistenceAdapter(CustomerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Customer save(Customer customer) {
        var entity = jpa.findById(customer.id().value())
                .map(existing -> {
                    existing.update(
                            toEmbeddable(customer.shippingAddress()),
                            customer.creditLimit().amount(),
                            customer.status());
                    return existing;
                })
                .orElseGet(() -> toEntity(customer));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Customer> findById(CustomerId id) {
        return jpa.findById(id.value()).map(CustomerPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsByEmail(EmailAddress email) {
        return jpa.existsByEmail(email.value());
    }

    private static CustomerJpaEntity toEntity(Customer customer) {
        return new CustomerJpaEntity(
                customer.id().value(),
                customer.fullName(),
                customer.email().value(),
                toEmbeddable(customer.shippingAddress()),
                customer.creditLimit().amount(),
                customer.creditLimit().currency().getCurrencyCode(),
                customer.status());
    }

    private static ShippingAddressEmbeddable toEmbeddable(PostalAddress address) {
        return new ShippingAddressEmbeddable(
                address.recipient(), address.street(), address.city(), address.postalCode(), address.countryCode());
    }

    private static Customer toDomain(CustomerJpaEntity entity) {
        var address = entity.getShippingAddress();
        var currency = Currency.getInstance(entity.getCreditLimitCurrency());
        var amount = entity.getCreditLimitAmount().setScale(currency.getDefaultFractionDigits());
        return Customer.restore(
                new CustomerId(entity.getId()),
                entity.getFullName(),
                new EmailAddress(entity.getEmail()),
                new PostalAddress(
                        address.getRecipient(),
                        address.getStreet(),
                        address.getCity(),
                        address.getPostalCode(),
                        address.getCountryCode()),
                new Money(amount, currency),
                entity.getStatus());
    }
}
