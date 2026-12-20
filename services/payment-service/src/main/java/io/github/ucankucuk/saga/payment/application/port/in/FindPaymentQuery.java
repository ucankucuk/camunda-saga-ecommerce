package io.github.ucankucuk.saga.payment.application.port.in;

import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.Payment;
import io.github.ucankucuk.saga.payment.domain.PaymentId;
import java.util.Optional;

/** Reads payments. */
public interface FindPaymentQuery {

    /** Returns the payment or throws {@code PaymentNotFoundException}. */
    Payment getPayment(PaymentId id);

    Optional<Payment> findByOrder(OrderId orderId);
}
