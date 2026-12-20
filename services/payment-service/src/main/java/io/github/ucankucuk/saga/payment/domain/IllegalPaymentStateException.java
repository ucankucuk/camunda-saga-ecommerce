package io.github.ucankucuk.saga.payment.domain;

/** The state machine does not allow this action in the current status. */
public class IllegalPaymentStateException extends RuntimeException {

    private final PaymentStatus currentStatus;

    public IllegalPaymentStateException(PaymentId id, PaymentStatus currentStatus, String action) {
        super("Payment " + id + " is " + currentStatus + " and cannot " + action);
        this.currentStatus = currentStatus;
    }

    public PaymentStatus currentStatus() {
        return currentStatus;
    }
}
