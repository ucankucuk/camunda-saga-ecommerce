package io.github.ucankucuk.saga.inventory.adapter.out.persistence;

import io.github.ucankucuk.saga.inventory.application.port.out.StockItemRepository;
import io.github.ucankucuk.saga.inventory.domain.OrderId;
import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.Reservation;
import io.github.ucankucuk.saga.inventory.domain.StockItem;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class StockItemPersistenceAdapter implements StockItemRepository {

    private final StockItemJpaRepository jpa;

    StockItemPersistenceAdapter(StockItemJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public StockItem save(StockItem stockItem) {
        var reservations = toEmbeddables(stockItem.reservations());
        var entity = jpa.findById(stockItem.productId().value())
                .map(existing -> {
                    existing.update(stockItem.quantityOnHand(), reservations);
                    return existing;
                })
                .orElseGet(() -> new StockItemJpaEntity(
                        stockItem.productId().value(), stockItem.quantityOnHand(), reservations));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<StockItem> findById(ProductId productId) {
        return jpa.findById(productId.value()).map(StockItemPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsById(ProductId productId) {
        return jpa.existsById(productId.value());
    }

    private static List<ReservationEmbeddable> toEmbeddables(List<Reservation> reservations) {
        return reservations.stream()
                .map(reservation ->
                        new ReservationEmbeddable(reservation.orderId().value(), reservation.quantity()))
                .toList();
    }

    private static StockItem toDomain(StockItemJpaEntity entity) {
        return StockItem.restore(
                new ProductId(entity.getProductId()),
                entity.getQuantityOnHand(),
                entity.getReservations().stream()
                        .map(row -> new Reservation(new OrderId(row.getOrderId()), row.getQuantity()))
                        .toList());
    }
}
