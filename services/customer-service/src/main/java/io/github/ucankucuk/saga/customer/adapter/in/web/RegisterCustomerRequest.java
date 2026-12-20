package io.github.ucankucuk.saga.customer.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record RegisterCustomerRequest(
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank String email,
        @NotNull @Valid PostalAddressDto shippingAddress,
        @NotNull @Valid MoneyDto creditLimit) {}
