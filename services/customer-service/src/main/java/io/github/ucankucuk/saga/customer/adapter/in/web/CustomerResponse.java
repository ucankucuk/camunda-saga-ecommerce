package io.github.ucankucuk.saga.customer.adapter.in.web;

import io.github.ucankucuk.saga.customer.domain.Customer;

record CustomerResponse(
        String id,
        String fullName,
        String email,
        PostalAddressDto shippingAddress,
        MoneyDto creditLimit,
        String status) {

    static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.id().toString(),
                customer.fullName(),
                customer.email().value(),
                PostalAddressDto.from(customer.shippingAddress()),
                MoneyDto.from(customer.creditLimit()),
                customer.status().name());
    }
}
