package io.github.ucankucuk.saga.catalog.domain;

import java.util.regex.Pattern;

/** Stock keeping unit: the business identifier of a product, for example {@code TSHIRT-RED-M}. */
public record Sku(String value) {

    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9-]{3,32}");

    public Sku {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "SKU must be 3-32 characters of upper case letters, digits or '-': " + value);
        }
    }
}
