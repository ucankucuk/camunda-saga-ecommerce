package io.github.ucankucuk.saga.payment.application.port.in;

import io.github.ucankucuk.saga.payment.domain.Payment;
import io.github.ucankucuk.saga.payment.domain.PaymentId;

/** Moves a payment through its state machine. All methods throw {@code PaymentNotFoundException} for unknown ids. */
public interface PaymentLifecycleUseCase {

    Payment capture(PaymentId id);

    Payment cancel(PaymentId id);

    Payment refund(PaymentId id);
}
