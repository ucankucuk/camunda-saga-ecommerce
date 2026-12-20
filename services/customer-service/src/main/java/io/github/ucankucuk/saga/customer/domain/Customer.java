package io.github.ucankucuk.saga.customer.domain;

import java.util.Objects;

/** A person who places orders. Aggregate root of the customer service. */
public final class Customer {

    private static final int MAX_NAME_LENGTH = 200;

    private final CustomerId id;
    private final String fullName;
    private final EmailAddress email;
    private PostalAddress shippingAddress;
    private Money creditLimit;
    private CustomerStatus status;

    private Customer(
            CustomerId id,
            String fullName,
            EmailAddress email,
            PostalAddress shippingAddress,
            Money creditLimit,
            CustomerStatus status) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.fullName = validName(fullName);
        this.email = Objects.requireNonNull(email, "email must not be null");
        this.shippingAddress = Objects.requireNonNull(shippingAddress, "shipping address must not be null");
        this.creditLimit = Objects.requireNonNull(creditLimit, "credit limit must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    /** Registers a new, active customer. */
    public static Customer register(
            String fullName, EmailAddress email, PostalAddress shippingAddress, Money creditLimit) {
        return new Customer(CustomerId.newId(), fullName, email, shippingAddress, creditLimit, CustomerStatus.ACTIVE);
    }

    /** Rebuilds a customer from stored state, for example in a persistence adapter. */
    public static Customer restore(
            CustomerId id,
            String fullName,
            EmailAddress email,
            PostalAddress shippingAddress,
            Money creditLimit,
            CustomerStatus status) {
        return new Customer(id, fullName, email, shippingAddress, creditLimit, status);
    }

    public void changeShippingAddress(PostalAddress newAddress) {
        this.shippingAddress = Objects.requireNonNull(newAddress, "shipping address must not be null");
    }

    public void changeCreditLimit(Money newLimit) {
        Objects.requireNonNull(newLimit, "credit limit must not be null");
        if (!newLimit.currency().equals(creditLimit.currency())) {
            throw new IllegalArgumentException("currency of a credit limit cannot change");
        }
        this.creditLimit = newLimit;
    }

    /** A blocked customer cannot place new orders. Blocking twice has no further effect. */
    public void block() {
        this.status = CustomerStatus.BLOCKED;
    }

    public void unblock() {
        this.status = CustomerStatus.ACTIVE;
    }

    public CustomerId id() {
        return id;
    }

    public String fullName() {
        return fullName;
    }

    public EmailAddress email() {
        return email;
    }

    public PostalAddress shippingAddress() {
        return shippingAddress;
    }

    public Money creditLimit() {
        return creditLimit;
    }

    public CustomerStatus status() {
        return status;
    }

    public boolean isActive() {
        return status == CustomerStatus.ACTIVE;
    }

    private static String validName(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("full name must be 1-" + MAX_NAME_LENGTH + " characters");
        }
        return name.strip();
    }
}
