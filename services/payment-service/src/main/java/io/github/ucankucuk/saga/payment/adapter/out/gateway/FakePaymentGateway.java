package io.github.ucankucuk.saga.payment.adapter.out.gateway;

import io.github.ucankucuk.saga.payment.application.port.out.PaymentGateway;
import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stands in for a real payment provider. It approves every amount up to a configurable limit and
 * declines larger amounts, so that a declined payment can be produced on purpose, for example to
 * trigger the compensation of the saga in phase 4. A real provider would be another adapter of the
 * same port.
 */
@Component
class FakePaymentGateway implements PaymentGateway {

    private final BigDecimal approvalLimit;

    FakePaymentGateway(@Value("${payment.fake-gateway.approval-limit:10000}") BigDecimal approvalLimit) {
        this.approvalLimit = approvalLimit;
    }

    @Override
    public AuthorizationResponse authorize(OrderId orderId, Money amount) {
        if (amount.amount().compareTo(approvalLimit) > 0) {
            return new Declined("Amount exceeds the approval limit of " + approvalLimit.toPlainString());
        }
        return new Approved(
                "AUTH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }
}
