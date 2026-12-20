package io.github.ucankucuk.saga.payment.application;

import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.Payment;

/** The order already has a payment for a different amount or customer. */
public class ConflictingPaymentException extends RuntimeException {

    public ConflictingPaymentException(Payment existing, Money requested) {
        super("Order " + existing.orderId() + " already has payment " + existing.id() + " of "
                + existing.amount().amount().toPlainString() + " "
                + existing.amount().currency()
                + ", cannot authorize " + requested.amount().toPlainString() + " " + requested.currency());
    }
}
