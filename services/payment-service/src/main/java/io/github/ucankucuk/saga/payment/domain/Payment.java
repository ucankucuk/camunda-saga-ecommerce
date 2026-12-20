package io.github.ucankucuk.saga.payment.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * The payment of one order. Aggregate root of the payment service and a small state machine, see
 * {@link PaymentStatus}.
 *
 * <p>Each transition is idempotent: repeating a step that already happened changes nothing, because a
 * saga step may be retried. A step that the state machine does not allow throws
 * {@link IllegalPaymentStateException}.
 */
public final class Payment {

    private final PaymentId id;
    private final OrderId orderId;
    private final CustomerId customerId;
    private final Money amount;
    private PaymentStatus status;
    private final String authorizationCode;
    private final String declineReason;

    private Payment(
            PaymentId id,
            OrderId orderId,
            CustomerId customerId,
            Money amount,
            PaymentStatus status,
            String authorizationCode,
            String declineReason) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.orderId = Objects.requireNonNull(orderId, "order id must not be null");
        this.customerId = Objects.requireNonNull(customerId, "customer id must not be null");
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        if (amount.amount().signum() == 0) {
            throw new IllegalArgumentException("amount must be greater than zero");
        }
        this.status = Objects.requireNonNull(status, "status must not be null");
        if (status == PaymentStatus.DECLINED) {
            this.authorizationCode = null;
            this.declineReason = requireText(declineReason, "decline reason");
        } else {
            this.authorizationCode = requireText(authorizationCode, "authorization code");
            this.declineReason = null;
        }
    }

    /** The payment provider approved the payment and reserved the money. */
    public static Payment authorized(OrderId orderId, CustomerId customerId, Money amount, String authorizationCode) {
        return new Payment(
                PaymentId.newId(), orderId, customerId, amount, PaymentStatus.AUTHORIZED, authorizationCode, null);
    }

    /** The payment provider refused the payment. It is recorded so that a retry gets the same answer. */
    public static Payment declined(OrderId orderId, CustomerId customerId, Money amount, String reason) {
        return new Payment(PaymentId.newId(), orderId, customerId, amount, PaymentStatus.DECLINED, null, reason);
    }

    /** Rebuilds a payment from stored state, for example in a persistence adapter. */
    public static Payment restore(
            PaymentId id,
            OrderId orderId,
            CustomerId customerId,
            Money amount,
            PaymentStatus status,
            String authorizationCode,
            String declineReason) {
        return new Payment(id, orderId, customerId, amount, status, authorizationCode, declineReason);
    }

    /** Takes the authorized money, for example when the order ships. */
    public void capture() {
        transition("capture", PaymentStatus.AUTHORIZED, PaymentStatus.CAPTURED);
    }

    /** Releases an authorization that was never captured. */
    public void cancel() {
        transition("cancel", PaymentStatus.AUTHORIZED, PaymentStatus.CANCELLED);
    }

    /** Pays captured money back to the customer. */
    public void refund() {
        transition("refund", PaymentStatus.CAPTURED, PaymentStatus.REFUNDED);
    }

    private void transition(String action, PaymentStatus from, PaymentStatus to) {
        if (status == to) {
            return;
        }
        if (status != from) {
            throw new IllegalPaymentStateException(id, status, action);
        }
        status = to;
    }

    public PaymentId id() {
        return id;
    }

    public OrderId orderId() {
        return orderId;
    }

    public CustomerId customerId() {
        return customerId;
    }

    public Money amount() {
        return amount;
    }

    public PaymentStatus status() {
        return status;
    }

    public Optional<String> authorizationCode() {
        return Optional.ofNullable(authorizationCode);
    }

    public Optional<String> declineReason() {
        return Optional.ofNullable(declineReason);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
