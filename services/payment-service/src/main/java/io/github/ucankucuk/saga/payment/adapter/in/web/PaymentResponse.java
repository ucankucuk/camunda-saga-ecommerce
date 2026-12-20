package io.github.ucankucuk.saga.payment.adapter.in.web;

import io.github.ucankucuk.saga.payment.domain.Payment;

record PaymentResponse(
        String id,
        String orderId,
        String customerId,
        MoneyDto amount,
        String status,
        String authorizationCode,
        String declineReason) {

    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.id().toString(),
                payment.orderId().toString(),
                payment.customerId().toString(),
                MoneyDto.from(payment.amount()),
                payment.status().name(),
                payment.authorizationCode().orElse(null),
                payment.declineReason().orElse(null));
    }
}
