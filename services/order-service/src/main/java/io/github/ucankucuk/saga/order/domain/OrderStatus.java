package io.github.ucankucuk.saga.order.domain;

/**
 * The states of an order. The checkout saga (phase 3) decides between the two outcomes.
 *
 * <pre>
 *   PENDING ─confirm─▶ CONFIRMED
 *      └─────reject──▶ REJECTED (with a reason)
 * </pre>
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    REJECTED
}
