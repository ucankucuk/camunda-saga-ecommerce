package io.github.ucankucuk.saga.order.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Only product ids and quantities: names and prices come from the catalog, never from the client. */
record PlaceOrderRequest(
        @NotBlank String customerId,
        @NotEmpty List<@Valid Line> lines,
        @Valid PostalAddressDto shippingAddress) {

    record Line(@NotBlank String productId, @Min(1) int quantity) {}
}
