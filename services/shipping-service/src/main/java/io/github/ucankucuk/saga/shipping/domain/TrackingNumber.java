package io.github.ucankucuk.saga.shipping.domain;

import java.util.regex.Pattern;

/** The number under which the carrier tracks a parcel, for example {@code SAGA-0012345678}. */
public record TrackingNumber(String value) {

    private static final Pattern FORMAT = Pattern.compile("[A-Z]{2,10}-\\d{10}");

    public TrackingNumber {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("not a valid tracking number: " + value);
        }
    }
}
