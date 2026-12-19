package io.github.ucankucuk.saga.catalog.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CreateProductRequest(
        @NotBlank String sku,
        @NotBlank @Size(max = 200) String name,
        @NotNull @Valid MoneyDto price) {}
