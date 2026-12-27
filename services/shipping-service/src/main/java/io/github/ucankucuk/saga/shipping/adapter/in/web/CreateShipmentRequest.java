package io.github.ucankucuk.saga.shipping.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record CreateShipmentRequest(
        @NotBlank String orderId, @NotNull @Valid PostalAddressDto address) {}
