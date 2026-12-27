package io.github.ucankucuk.saga.shipping.adapter.in.web;

import io.github.ucankucuk.saga.shipping.application.port.in.CreateShipmentUseCase;
import io.github.ucankucuk.saga.shipping.application.port.in.CreateShipmentUseCase.CreateShipmentCommand;
import io.github.ucankucuk.saga.shipping.application.port.in.FindShipmentQuery;
import io.github.ucankucuk.saga.shipping.application.port.in.ShipmentLifecycleUseCase;
import io.github.ucankucuk.saga.shipping.domain.OrderId;
import io.github.ucankucuk.saga.shipping.domain.ShipmentId;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shipments")
class ShipmentController {

    private final CreateShipmentUseCase createShipment;
    private final ShipmentLifecycleUseCase lifecycle;
    private final FindShipmentQuery findShipment;

    ShipmentController(
            CreateShipmentUseCase createShipment, ShipmentLifecycleUseCase lifecycle, FindShipmentQuery findShipment) {
        this.createShipment = createShipment;
        this.lifecycle = lifecycle;
        this.findShipment = findShipment;
    }

    /** 201 when this call created the shipment, 200 when the order already had the same shipment. */
    @PostMapping
    ResponseEntity<ShipmentResponse> create(@Valid @RequestBody CreateShipmentRequest request) {
        var result = createShipment.createShipment(new CreateShipmentCommand(
                OrderId.of(request.orderId()), request.address().toDomain()));
        var body = ShipmentResponse.from(result.shipment());
        return result.created()
                ? ResponseEntity.created(URI.create("/api/shipments/" + body.id()))
                        .body(body)
                : ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    ShipmentResponse get(@PathVariable String id) {
        return ShipmentResponse.from(findShipment.getShipment(ShipmentId.of(id)));
    }

    @GetMapping
    List<ShipmentResponse> findByOrder(@RequestParam String orderId) {
        return findShipment.findByOrder(OrderId.of(orderId)).stream()
                .map(ShipmentResponse::from)
                .toList();
    }

    @PostMapping("/{id}/dispatch")
    ShipmentResponse dispatch(@PathVariable String id) {
        return ShipmentResponse.from(lifecycle.dispatch(ShipmentId.of(id)));
    }

    @PostMapping("/{id}/deliver")
    ShipmentResponse deliver(@PathVariable String id) {
        return ShipmentResponse.from(lifecycle.deliver(ShipmentId.of(id)));
    }

    @PostMapping("/{id}/cancel")
    ShipmentResponse cancel(@PathVariable String id) {
        return ShipmentResponse.from(lifecycle.cancel(ShipmentId.of(id)));
    }
}
