package io.github.ucankucuk.saga.customer.adapter.in.web;

import io.github.ucankucuk.saga.customer.domain.PostalAddress;
import jakarta.validation.constraints.NotBlank;

record PostalAddressDto(
        @NotBlank String recipient,
        @NotBlank String street,
        @NotBlank String city,
        @NotBlank String postalCode,
        @NotBlank String countryCode) {

    static PostalAddressDto from(PostalAddress address) {
        return new PostalAddressDto(
                address.recipient(), address.street(), address.city(), address.postalCode(), address.countryCode());
    }

    PostalAddress toDomain() {
        return new PostalAddress(recipient, street, city, postalCode, countryCode);
    }
}
