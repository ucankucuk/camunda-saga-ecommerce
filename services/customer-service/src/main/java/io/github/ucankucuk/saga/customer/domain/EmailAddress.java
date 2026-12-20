package io.github.ucankucuk.saga.customer.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * An email address, stored in lower case so that {@code Ada@Example.com} and {@code ada@example.com}
 * are the same customer. The check is deliberately simple: only a confirmation mail proves an address.
 */
public record EmailAddress(String value) {

    private static final int MAX_LENGTH = 254;
    private static final Pattern FORMAT = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public EmailAddress {
        if (value == null) {
            throw new IllegalArgumentException("email must not be null");
        }
        value = value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("not a valid email address: " + value);
        }
    }
}
