package io.github.ucankucuk.saga.payment.domain;

/**
 * The states of a payment.
 *
 * <pre>
 *   (authorize) ─┬─▶ AUTHORIZED ─capture─▶ CAPTURED ─refund─▶ REFUNDED
 *                │        └──────cancel──▶ CANCELLED
 *                └─▶ DECLINED
 * </pre>
 *
 * DECLINED, CANCELLED and REFUNDED are final.
 */
public enum PaymentStatus {
    AUTHORIZED,
    DECLINED,
    CAPTURED,
    CANCELLED,
    REFUNDED
}
