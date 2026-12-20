package io.github.ucankucuk.saga.inventory.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

record RegisterStockItemRequest(
        @NotBlank String productId, @NotNull @PositiveOrZero Integer quantity) {}
