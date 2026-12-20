package io.github.ucankucuk.saga.payment.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.payment.TestcontainersConfiguration;
import io.github.ucankucuk.saga.payment.application.port.out.PaymentRepository;
import io.github.ucankucuk.saga.payment.domain.CustomerId;
import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.Payment;
import io.github.ucankucuk.saga.payment.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Checks that the persistence adapter stores and restores the whole aggregate. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PaymentPersistenceAdapterTests {

    @Autowired
    private PaymentRepository payments;

    @Test
    void savesAndRestoresAnAuthorizedPayment() {
        var payment = Payment.authorized(OrderId.newId(), CustomerId.newId(), Money.of("49.90", "EUR"), "AUTH-1");

        payments.save(payment);

        assertThat(payments.findById(payment.id()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(payment);
        assertThat(payments.findByOrderId(payment.orderId()))
                .get()
                .extracting(Payment::id)
                .isEqualTo(payment.id());
    }

    @Test
    void savesADeclinedPayment() {
        var payment = Payment.declined(OrderId.newId(), CustomerId.newId(), Money.of("99999", "TRY"), "limit");

        payments.save(payment);

        assertThat(payments.findById(payment.id()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(payment);
    }

    @Test
    void savesStatusChanges() {
        var payment =
                payments.save(Payment.authorized(OrderId.newId(), CustomerId.newId(), Money.of("10", "EUR"), "AUTH-2"));

        payment.capture();
        payments.save(payment);

        assertThat(payments.findById(payment.id()).orElseThrow().status()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void unknownOrderHasNoPayment() {
        assertThat(payments.findByOrderId(OrderId.newId())).isEmpty();
    }
}
