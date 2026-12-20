package io.github.ucankucuk.saga.payment.application;

import io.github.ucankucuk.saga.payment.application.port.in.AuthorizePaymentUseCase;
import io.github.ucankucuk.saga.payment.application.port.in.FindPaymentQuery;
import io.github.ucankucuk.saga.payment.application.port.in.PaymentLifecycleUseCase;
import io.github.ucankucuk.saga.payment.application.port.out.PaymentGateway;
import io.github.ucankucuk.saga.payment.application.port.out.PaymentGateway.Approved;
import io.github.ucankucuk.saga.payment.application.port.out.PaymentGateway.Declined;
import io.github.ucankucuk.saga.payment.application.port.out.PaymentRepository;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.Payment;
import io.github.ucankucuk.saga.payment.domain.PaymentId;
import java.util.Optional;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class PaymentService implements AuthorizePaymentUseCase, PaymentLifecycleUseCase, FindPaymentQuery {

    private final PaymentRepository payments;
    private final PaymentGateway gateway;

    PaymentService(PaymentRepository payments, PaymentGateway gateway) {
        this.payments = payments;
        this.gateway = gateway;
    }

    @Override
    public AuthorizationResult authorize(AuthorizePaymentCommand command) {
        var existing = payments.findByOrderId(command.orderId());
        if (existing.isPresent()) {
            var payment = existing.get();
            if (!payment.amount().equals(command.amount())
                    || !payment.customerId().equals(command.customerId())) {
                throw new ConflictingPaymentException(payment, command.amount());
            }
            return new AuthorizationResult(payment, false);
        }
        var payment = switch (gateway.authorize(command.orderId(), command.amount())) {
            case Approved approved ->
                Payment.authorized(
                        command.orderId(), command.customerId(), command.amount(), approved.authorizationCode());
            case Declined declined ->
                Payment.declined(command.orderId(), command.customerId(), command.amount(), declined.reason());
        };
        return new AuthorizationResult(payments.save(payment), true);
    }

    @Override
    public Payment capture(PaymentId id) {
        return change(id, Payment::capture);
    }

    @Override
    public Payment cancel(PaymentId id) {
        return change(id, Payment::cancel);
    }

    @Override
    public Payment refund(PaymentId id) {
        return change(id, Payment::refund);
    }

    @Override
    @Transactional(readOnly = true)
    public Payment getPayment(PaymentId id) {
        return load(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByOrder(OrderId orderId) {
        return payments.findByOrderId(orderId);
    }

    private Payment change(PaymentId id, Consumer<Payment> action) {
        var payment = load(id);
        action.accept(payment);
        return payments.save(payment);
    }

    private Payment load(PaymentId id) {
        return payments.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }
}
