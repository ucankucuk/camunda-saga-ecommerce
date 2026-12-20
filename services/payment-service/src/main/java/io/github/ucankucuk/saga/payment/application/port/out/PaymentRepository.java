package io.github.ucankucuk.saga.payment.application.port.out;

import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.Payment;
import io.github.ucankucuk.saga.payment.domain.PaymentId;
import java.util.Optional;

/** Storage of payments, implemented by a persistence adapter. */
public interface PaymentRepository {

    Payment save(Payment payment);

    Optional<Payment> findById(PaymentId id);

    Optional<Payment> findByOrderId(OrderId orderId);
}
