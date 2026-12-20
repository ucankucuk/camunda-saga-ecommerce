package io.github.ucankucuk.saga.payment.application.port.in;

import io.github.ucankucuk.saga.payment.domain.CustomerId;
import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.Payment;

/**
 * Asks the payment provider to authorize the amount of an order. There is at most one payment per
 * order: authorizing the same order again returns the existing payment instead of charging twice.
 */
public interface AuthorizePaymentUseCase {

    AuthorizationResult authorize(AuthorizePaymentCommand command);

    record AuthorizePaymentCommand(OrderId orderId, CustomerId customerId, Money amount) {}

    /** The payment and whether this call created it or found it from an earlier call. */
    record AuthorizationResult(Payment payment, boolean created) {}
}
