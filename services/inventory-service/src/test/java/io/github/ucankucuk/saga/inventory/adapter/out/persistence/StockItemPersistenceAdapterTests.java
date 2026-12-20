package io.github.ucankucuk.saga.inventory.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.inventory.TestcontainersConfiguration;
import io.github.ucankucuk.saga.inventory.application.port.out.StockItemRepository;
import io.github.ucankucuk.saga.inventory.domain.OrderId;
import io.github.ucankucuk.saga.inventory.domain.ProductId;
import io.github.ucankucuk.saga.inventory.domain.Reservation;
import io.github.ucankucuk.saga.inventory.domain.StockItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Checks that the persistence adapter stores and restores the whole aggregate, reservations included. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class StockItemPersistenceAdapterTests {

    @Autowired
    private StockItemRepository stockItems;

    @Test
    void savesAndRestoresAStockItemWithReservations() {
        var item = StockItem.create(ProductId.newId(), 10);
        item.reserve(OrderId.newId(), 3);
        item.reserve(OrderId.newId(), 2);

        stockItems.save(item);

        assertThat(stockItems.findById(item.productId()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(item);
        assertThat(stockItems.existsById(item.productId())).isTrue();
    }

    @Test
    void savesAddedAndReleasedReservations() {
        var first = OrderId.newId();
        var second = OrderId.newId();
        var item = StockItem.create(ProductId.newId(), 10);
        item.reserve(first, 3);
        stockItems.save(item);

        item.release(first);
        item.reserve(second, 5);
        item.receive(2);
        stockItems.save(item);

        var stored = stockItems.findById(item.productId()).orElseThrow();
        assertThat(stored.quantityOnHand()).isEqualTo(12);
        assertThat(stored.reservations()).containsExactly(new Reservation(second, 5));
    }

    @Test
    void unknownStockItemIsEmpty() {
        assertThat(stockItems.findById(ProductId.newId())).isEmpty();
    }
}
