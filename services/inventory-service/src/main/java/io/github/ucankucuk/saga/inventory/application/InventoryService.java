package io.github.ucankucuk.saga.inventory.application;

import io.github.ucankucuk.saga.inventory.application.port.in.FindStockItemQuery;
import io.github.ucankucuk.saga.inventory.application.port.in.ReceiveStockUseCase;
import io.github.ucankucuk.saga.inventory.application.port.in.RegisterStockItemUseCase;
import io.github.ucankucuk.saga.inventory.application.port.in.StockReservationUseCase;
import io.github.ucankucuk.saga.inventory.application.port.out.StockItemRepository;
import io.github.ucankucuk.saga.inventory.domain.OrderId;
import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.StockItem;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class InventoryService
        implements RegisterStockItemUseCase, ReceiveStockUseCase, StockReservationUseCase, FindStockItemQuery {

    private final StockItemRepository stockItems;

    InventoryService(StockItemRepository stockItems) {
        this.stockItems = stockItems;
    }

    @Override
    public StockItem registerStockItem(ProductId productId, int initialQuantity) {
        if (stockItems.existsById(productId)) {
            throw new DuplicateStockItemException(productId);
        }
        return stockItems.save(StockItem.create(productId, initialQuantity));
    }

    @Override
    public StockItem receiveStock(ProductId productId, int quantity) {
        return change(productId, item -> item.receive(quantity));
    }

    @Override
    public StockItem reserve(ReserveStockCommand command) {
        return change(command.productId(), item -> item.reserve(command.orderId(), command.quantity()));
    }

    @Override
    public void release(ProductId productId, OrderId orderId) {
        change(productId, item -> item.release(orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public StockItem getStockItem(ProductId productId) {
        return load(productId);
    }

    private StockItem change(ProductId productId, Consumer<StockItem> action) {
        var item = load(productId);
        action.accept(item);
        return stockItems.save(item);
    }

    private StockItem load(ProductId productId) {
        return stockItems.findById(productId).orElseThrow(() -> new StockItemNotFoundException(productId));
    }
}
