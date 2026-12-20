package io.github.ucankucuk.saga.payment.adapter.out.persistence;

import io.github.ucankucuk.saga.payment.application.port.out.PaymentRepository;
import io.github.ucankucuk.saga.payment.domain.CustomerId;
import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.Payment;
import io.github.ucankucuk.saga.payment.domain.PaymentId;
import java.util.Currency;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class PaymentPersistenceAdapter implements PaymentRepository {

    private final PaymentJpaRepository jpa;

    PaymentPersistenceAdapter(PaymentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Payment save(Payment payment) {
        var entity = jpa.findById(payment.id().value())
                .map(existing -> {
                    existing.updateStatus(payment.status());
                    return existing;
                })
                .orElseGet(() -> toEntity(payment));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Payment> findById(PaymentId id) {
        return jpa.findById(id.value()).map(PaymentPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Payment> findByOrderId(OrderId orderId) {
        return jpa.findByOrderId(orderId.value()).map(PaymentPersistenceAdapter::toDomain);
    }

    private static PaymentJpaEntity toEntity(Payment payment) {
        return new PaymentJpaEntity(
                payment.id().value(),
                payment.orderId().value(),
                payment.customerId().value(),
                payment.amount().amount(),
                payment.amount().currency().getCurrencyCode(),
                payment.status(),
                payment.authorizationCode().orElse(null),
                payment.declineReason().orElse(null));
    }

    private static Payment toDomain(PaymentJpaEntity entity) {
        var currency = Currency.getInstance(entity.getCurrency());
        var amount = entity.getAmount().setScale(currency.getDefaultFractionDigits());
        return Payment.restore(
                new PaymentId(entity.getId()),
                new OrderId(entity.getOrderId()),
                new CustomerId(entity.getCustomerId()),
                new Money(amount, currency),
                entity.getStatus(),
                entity.getAuthorizationCode(),
                entity.getDeclineReason());
    }
}
