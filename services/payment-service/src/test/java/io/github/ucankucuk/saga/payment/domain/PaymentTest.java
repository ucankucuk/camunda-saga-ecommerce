package io.github.ucankucuk.saga.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PaymentTest {

    private static final OrderId ORDER = OrderId.newId();
    private static final CustomerId CUSTOMER = CustomerId.newId();
    private static final Money AMOUNT = Money.of("249.90", "TRY");

    @Test
    void anAuthorizedPaymentKeepsTheAuthorizationCode() {
        var payment = authorized();

        assertThat(payment.id()).isNotNull();
        assertThat(payment.orderId()).isEqualTo(ORDER);
        assertThat(payment.customerId()).isEqualTo(CUSTOMER);
        assertThat(payment.amount()).isEqualTo(AMOUNT);
        assertThat(payment.status()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(payment.authorizationCode()).contains("AUTH-1");
        assertThat(payment.declineReason()).isEmpty();
    }

    @Test
    void aDeclinedPaymentKeepsTheReason() {
        var payment = Payment.declined(ORDER, CUSTOMER, AMOUNT, "limit exceeded");

        assertThat(payment.status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(payment.declineReason()).contains("limit exceeded");
        assertThat(payment.authorizationCode()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void anAuthorizationNeedsACode(String code) {
        assertThatIllegalArgumentException().isThrownBy(() -> Payment.authorized(ORDER, CUSTOMER, AMOUNT, code));
    }

    @Test
    void aZeroAmountCannotBePaid() {
        var zero = Money.of("0", "TRY");

        assertThatIllegalArgumentException().isThrownBy(() -> Payment.authorized(ORDER, CUSTOMER, zero, "AUTH-1"));
    }

    @Test
    void anAuthorizedPaymentCanBeCapturedAndThenRefunded() {
        var payment = authorized();

        payment.capture();
        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);

        payment.refund();
        assertThat(payment.status()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void anAuthorizedPaymentCanBeCancelled() {
        var payment = authorized();

        payment.cancel();

        assertThat(payment.status()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void repeatingAStepThatIsAlreadyDoneChangesNothing() {
        var payment = authorized();

        payment.capture();
        payment.capture();
        payment.refund();
        payment.refund();
        assertThat(payment.status()).isEqualTo(PaymentStatus.REFUNDED);

        var other = authorized();
        other.cancel();
        other.cancel();
        assertThat(other.status()).isEqualTo(PaymentStatus.CANCELLED);
    }

    static Stream<Arguments> illegalTransitions() {
        Consumer<Payment> capture = Payment::capture;
        Consumer<Payment> cancel = Payment::cancel;
        Consumer<Payment> refund = Payment::refund;
        return Stream.of(
                Arguments.of(PaymentStatus.AUTHORIZED, "refund", refund),
                Arguments.of(PaymentStatus.CAPTURED, "cancel", cancel),
                Arguments.of(PaymentStatus.CANCELLED, "capture", capture),
                Arguments.of(PaymentStatus.CANCELLED, "refund", refund),
                Arguments.of(PaymentStatus.REFUNDED, "capture", capture),
                Arguments.of(PaymentStatus.REFUNDED, "cancel", cancel),
                Arguments.of(PaymentStatus.DECLINED, "capture", capture),
                Arguments.of(PaymentStatus.DECLINED, "cancel", cancel),
                Arguments.of(PaymentStatus.DECLINED, "refund", refund));
    }

    @ParameterizedTest(name = "{1} is not allowed when {0}")
    @MethodSource("illegalTransitions")
    void rejectsTransitionsThatTheStateMachineDoesNotAllow(
            PaymentStatus status, String action, Consumer<Payment> transition) {
        var payment = Payment.restore(
                PaymentId.newId(),
                ORDER,
                CUSTOMER,
                AMOUNT,
                status,
                status == PaymentStatus.DECLINED ? null : "AUTH-1",
                status == PaymentStatus.DECLINED ? "declined" : null);

        assertThatExceptionOfType(IllegalPaymentStateException.class)
                .isThrownBy(() -> transition.accept(payment))
                .withMessageContaining(status.name())
                .withMessageContaining(action);
        assertThat(payment.status()).isEqualTo(status);
    }

    @Test
    void restoresStoredState() {
        var id = PaymentId.newId();

        var payment = Payment.restore(id, ORDER, CUSTOMER, AMOUNT, PaymentStatus.CAPTURED, "AUTH-9", null);

        assertThat(payment.id()).isEqualTo(id);
        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payment.authorizationCode()).contains("AUTH-9");
    }

    private static Payment authorized() {
        return Payment.authorized(ORDER, CUSTOMER, AMOUNT, "AUTH-1");
    }
}
