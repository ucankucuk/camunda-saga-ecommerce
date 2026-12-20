package io.github.ucankucuk.saga.inventory.adapter.in.web;

import io.github.ucankucuk.saga.inventory.application.port.in.FindStockItemQuery;
import io.github.ucankucuk.saga.inventory.application.port.in.ReceiveStockUseCase;
import io.github.ucankucuk.saga.inventory.application.port.in.RegisterStockItemUseCase;
import io.github.ucankucuk.saga.inventory.application.port.in.StockReservationUseCase;
import io.github.ucankucuk.saga.inventory.application.port.in.StockReservationUseCase.ReserveStockCommand;
import io.github.ucankucuk.saga.inventory.domain.OrderId;
import io.github.ucankucuk.saga.inventory.domain.ProductId;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock-items")
class StockItemController {

    private final RegisterStockItemUseCase registerStockItem;
    private final ReceiveStockUseCase receiveStock;
    private final StockReservationUseCase reservations;
    private final FindStockItemQuery findStockItem;

    StockItemController(
            RegisterStockItemUseCase registerStockItem,
            ReceiveStockUseCase receiveStock,
            StockReservationUseCase reservations,
            FindStockItemQuery findStockItem) {
        this.registerStockItem = registerStockItem;
        this.receiveStock = receiveStock;
        this.reservations = reservations;
        this.findStockItem = findStockItem;
    }

    @PostMapping
    ResponseEntity<StockItemResponse> register(@Valid @RequestBody RegisterStockItemRequest request) {
        var item = registerStockItem.registerStockItem(ProductId.of(request.productId()), request.quantity());
        return ResponseEntity.created(URI.create("/api/stock-items/" + item.productId()))
                .body(StockItemResponse.from(item));
    }

    @GetMapping("/{productId}")
    StockItemResponse get(@PathVariable String productId) {
        return StockItemResponse.from(findStockItem.getStockItem(ProductId.of(productId)));
    }

    @PostMapping("/{productId}/receipts")
    StockItemResponse receive(@PathVariable String productId, @Valid @RequestBody QuantityRequest request) {
        return StockItemResponse.from(receiveStock.receiveStock(ProductId.of(productId), request.quantity()));
    }

    /**
     * PUT, because the client names the resource (the order id) and repeating the request has the same
     * effect: an idempotent reservation that a retried saga step can call again.
     */
    @PutMapping("/{productId}/reservations/{orderId}")
    StockItemResponse reserve(
            @PathVariable String productId, @PathVariable String orderId, @Valid @RequestBody QuantityRequest request) {
        return StockItemResponse.from(reservations.reserve(
                new ReserveStockCommand(ProductId.of(productId), OrderId.of(orderId), request.quantity())));
    }

    /** Idempotent as well: releasing twice still answers 204. */
    @DeleteMapping("/{productId}/reservations/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void release(@PathVariable String productId, @PathVariable String orderId) {
        reservations.release(ProductId.of(productId), OrderId.of(orderId));
    }
}
