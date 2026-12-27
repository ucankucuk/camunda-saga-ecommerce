package io.github.ucankucuk.saga.order.application;

import java.util.List;

/** The order cannot be placed because the customer or the products do not allow it. */
public class OrderPlacementRejectedException extends RuntimeException {

    /** Why the order was not placed; part of the API as the {@code reason} problem detail property. */
    public enum Reason {
        UNKNOWN_CUSTOMER,
        CUSTOMER_BLOCKED,
        UNKNOWN_PRODUCTS,
        INACTIVE_PRODUCTS,
        MIXED_CURRENCIES
    }

    private final Reason reason;
    private final List<String> productIds;

    public OrderPlacementRejectedException(Reason reason, String message) {
        this(reason, message, List.of());
    }

    public OrderPlacementRejectedException(Reason reason, String message, List<String> productIds) {
        super(message);
        this.reason = reason;
        this.productIds = List.copyOf(productIds);
    }

    public Reason reason() {
        return reason;
    }

    /** The products the reason is about, sorted; empty for customer reasons. */
    public List<String> productIds() {
        return productIds;
    }
}
