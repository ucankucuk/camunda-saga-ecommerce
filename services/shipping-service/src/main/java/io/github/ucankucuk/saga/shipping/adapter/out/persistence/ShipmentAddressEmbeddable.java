package io.github.ucankucuk.saga.shipping.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** The address columns of the shipment table, grouped like the PostalAddress value object. */
@Embeddable
class ShipmentAddressEmbeddable {

    @Column(name = "address_recipient", nullable = false, length = 200)
    private String recipient;

    @Column(name = "address_street", nullable = false, length = 200)
    private String street;

    @Column(name = "address_city", nullable = false, length = 200)
    private String city;

    @Column(name = "address_postal_code", nullable = false, length = 200)
    private String postalCode;

    @Column(name = "address_country_code", nullable = false, length = 2)
    private String countryCode;

    protected ShipmentAddressEmbeddable() {}

    ShipmentAddressEmbeddable(String recipient, String street, String city, String postalCode, String countryCode) {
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
