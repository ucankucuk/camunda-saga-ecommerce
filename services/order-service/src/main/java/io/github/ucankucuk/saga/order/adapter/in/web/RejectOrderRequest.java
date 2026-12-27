package io.github.ucankucuk.saga.order.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record RejectOrderRequest(@NotBlank @Size(max = 500) String reason) {}
