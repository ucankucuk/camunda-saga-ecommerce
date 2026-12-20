package io.github.ucankucuk.saga.customer.adapter.in.web;

import io.github.ucankucuk.saga.customer.domain.Money;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Money in the REST API: the amount as a decimal string to avoid floating point issues. */
record MoneyDto(
        @NotBlank String amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {

    static MoneyDto from(Money money) {
        return new MoneyDto(money.amount().toPlainString(), money.currency().getCurrencyCode());
    }

    Money toDomain() {
        return Money.of(amount, currency);
    }
}
