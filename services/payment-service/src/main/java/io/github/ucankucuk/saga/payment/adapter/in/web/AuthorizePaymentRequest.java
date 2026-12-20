package io.github.ucankucuk.saga.payment.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record AuthorizePaymentRequest(
        @NotBlank String orderId,
        @NotBlank String customerId,
        @NotNull @Valid MoneyDto amount) {}
