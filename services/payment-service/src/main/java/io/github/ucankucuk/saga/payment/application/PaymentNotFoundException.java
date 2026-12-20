package io.github.ucankucuk.saga.payment.application;

import io.github.ucankucuk.saga.payment.domain.PaymentId;

/** Thrown when a payment does not exist. */
public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(PaymentId id) {
        super("Payment " + id + " not found");
    }
}
