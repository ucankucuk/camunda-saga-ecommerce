package io.github.ucankucuk.saga.customer.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** The shipping address columns of the customer table, grouped like the PostalAddress value object. */
@Embeddable
class ShippingAddressEmbeddable {

    @Column(name = "shipping_recipient", nullable = false, length = 200)
    private String recipient;

    @Column(name = "shipping_street", nullable = false, length = 200)
    private String street;

    @Column(name = "shipping_city", nullable = false, length = 200)
    private String city;

    @Column(name = "shipping_postal_code", nullable = false, length = 200)
    private String postalCode;

    @Column(name = "shipping_country_code", nullable = false, length = 2)
    private String countryCode;

    protected ShippingAddressEmbeddable() {}

    ShippingAddressEmbeddable(String recipient, String street, String city, String postalCode, String countryCode) {
        this.recipient = recipient;
        this.street = street;
        this.city = city;
        this.postalCode = postalCode;
        this.countryCode = countryCode;
    }

    String getRecipient() {
        return recipient;
    }

    String getStreet() {
        return street;
    }

    String getCity() {
        return city;
    }

    String getPostalCode() {
        return postalCode;
    }

    String getCountryCode() {
        return countryCode;
    }
}
