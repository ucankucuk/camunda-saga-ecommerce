package io.github.ucankucuk.saga.order.adapter.in.web;

import io.github.ucankucuk.saga.order.application.port.in.FindOrderQuery;
import io.github.ucankucuk.saga.order.application.port.in.OrderOutcomeUseCase;
import io.github.ucankucuk.saga.order.application.port.in.PlaceOrderUseCase;
import io.github.ucankucuk.saga.order.application.port.in.PlaceOrderUseCase.PlaceOrderCommand;
import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.IdempotencyKey;
import io.github.ucankucuk.saga.order.domain.OrderId;
import io.github.ucankucuk.saga.order.domain.ProductId;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
class OrderController {

    private final PlaceOrderUseCase placeOrder;
    private final OrderOutcomeUseCase outcome;
    private final FindOrderQuery findOrder;

    OrderController(PlaceOrderUseCase placeOrder, OrderOutcomeUseCase outcome, FindOrderQuery findOrder) {
        this.placeOrder = placeOrder;
        this.outcome = outcome;
        this.findOrder = findOrder;
    }

    /**
     * 201 when this call placed the order, 200 when the same {@code Idempotency-Key} already placed it.
     * The client generates the key once per checkout and sends it again on every retry.
     */
    @PostMapping
    ResponseEntity<OrderResponse> place(
            @RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody PlaceOrderRequest request) {
        var quantities = new HashMap<ProductId, Integer>();
        for (var line : request.lines()) {
            if (quantities.put(ProductId.of(line.productId()), line.quantity()) != null) {
                throw new IllegalArgumentException("product " + line.productId() + " appears twice");
            }
        }
        var result = placeOrder.placeOrder(new PlaceOrderCommand(
                new IdempotencyKey(idempotencyKey),
                CustomerId.of(request.customerId()),
                quantities,
                Optional.ofNullable(request.shippingAddress()).map(PostalAddressDto::toDomain)));
        var body = OrderResponse.from(result.order());
        return result.created()
                ? ResponseEntity.created(URI.create("/api/orders/" + body.id())).body(body)
                : ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    OrderResponse get(@PathVariable String id) {
        return OrderResponse.from(findOrder.getOrder(OrderId.of(id)));
    }

    @GetMapping
    List<OrderResponse> findByCustomer(@RequestParam String customerId) {
        return findOrder.findByCustomer(CustomerId.of(customerId)).stream()
                .map(OrderResponse::from)
                .toList();
    }

    /** Called by the checkout saga in phase 3; exposed over REST so it can be tried by hand now. */
    @PostMapping("/{id}/confirm")
    OrderResponse confirm(@PathVariable String id) {
        return OrderResponse.from(outcome.confirm(OrderId.of(id)));
    }

    /** Called by the checkout saga in phase 3; exposed over REST so it can be tried by hand now. */
    @PostMapping("/{id}/reject")
    OrderResponse reject(@PathVariable String id, @Valid @RequestBody RejectOrderRequest request) {
        return OrderResponse.from(outcome.reject(OrderId.of(id), request.reason()));
    }
}
