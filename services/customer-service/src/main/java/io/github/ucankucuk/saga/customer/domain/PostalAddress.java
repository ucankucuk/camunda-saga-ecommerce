package io.github.ucankucuk.saga.customer.domain;

import java.util.Locale;
import java.util.Set;

/** The address an order is shipped to. A value object: change the address by replacing it. */
public record PostalAddress(String recipient, String street, String city, String postalCode, String countryCode) {

    private static final int MAX_LENGTH = 200;
    private static final Set<String> COUNTRY_CODES = Locale.getISOCountries(Locale.IsoCountryCode.PART1_ALPHA2);

    public PostalAddress {
        recipient = required("recipient", recipient);
        street = required("street", street);
        city = required("city", city);
        postalCode = required("postalCode", postalCode);
        countryCode = required("countryCode", countryCode).toUpperCase(Locale.ROOT);
        if (!COUNTRY_CODES.contains(countryCode)) {
            throw new IllegalArgumentException("countryCode must be an ISO 3166-1 alpha-2 code: " + countryCode);
        }
    }

    private static String required(String field, String value) {
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(field + " must be 1-" + MAX_LENGTH + " characters");
        }
        return value.strip();
    }
}
