package io.github.ucankucuk.saga.inventory.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Body of a goods receipt and of a reservation. */
record QuantityRequest(@NotNull @Positive Integer quantity) {}
