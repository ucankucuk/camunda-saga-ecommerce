package io.github.ucankucuk.saga.payment.application.port.out;

import io.github.ucankucuk.saga.payment.domain.Money;
import io.github.ucankucuk.saga.payment.domain.OrderId;

/**
 * The external payment provider (a bank or a PSP). The application only knows this port; which
 * provider is behind it is decided by an adapter.
 */
public interface PaymentGateway {

    AuthorizationResponse authorize(OrderId orderId, Money amount);

    /** The answer of the provider: approved with a code, or declined with a reason. */
    sealed interface AuthorizationResponse permits Approved, Declined {}

    record Approved(String authorizationCode) implements AuthorizationResponse {}

    record Declined(String reason) implements AuthorizationResponse {}
}
