package io.github.ucankucuk.saga.payment.adapter.out.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.payment.application.port.out.PaymentGateway.Approved;
import io.github.ucankucuk.saga.payment.application.port.out.PaymentGateway.Declined;
import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FakePaymentGatewayTest {

    private final FakePaymentGateway gateway = new FakePaymentGateway(new BigDecimal("1000"));

    @Test
    void approvesAmountsUpToTheLimit() {
        var result = gateway.authorize(OrderId.newId(), Money.of("1000.00", "TRY"));

        assertThat(result)
                .isInstanceOfSatisfying(
                        Approved.class,
                        approved -> assertThat(approved.authorizationCode()).startsWith("AUTH-"));
    }

    @Test
    void declinesAmountsAboveTheLimit() {
        var result = gateway.authorize(OrderId.newId(), Money.of("1000.01", "TRY"));

        assertThat(result)
                .isInstanceOfSatisfying(
                        Declined.class,
                        declined -> assertThat(declined.reason()).contains("1000"));
    }
}
