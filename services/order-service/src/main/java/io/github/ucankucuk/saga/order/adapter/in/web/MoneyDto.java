package io.github.ucankucuk.saga.order.adapter.in.web;

import io.github.ucankucuk.saga.order.domain.Money;

/** Money in the REST API: the amount as a decimal string to avoid floating point issues. */
record MoneyDto(String amount, String currency) {

    static MoneyDto from(Money money) {
        return new MoneyDto(money.amount().toPlainString(), money.currency().getCurrencyCode());
    }
}
