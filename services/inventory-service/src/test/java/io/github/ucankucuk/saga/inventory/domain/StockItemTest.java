package io.github.ucankucuk.saga.inventory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StockItemTest {

    private static final ProductId PRODUCT = ProductId.newId();
    private static final OrderId ORDER_1 = OrderId.newId();
    private static final OrderId ORDER_2 = OrderId.newId();

    @Test
    void newStockItemHasEverythingAvailable() {
        var item = StockItem.create(PRODUCT, 10);

        assertThat(item.productId()).isEqualTo(PRODUCT);
        assertThat(item.quantityOnHand()).isEqualTo(10);
        assertThat(item.reservedQuantity()).isZero();
        assertThat(item.availableQuantity()).isEqualTo(10);
        assertThat(item.reservations()).isEmpty();
    }

    @Test
    void canStartWithoutStock() {
        assertThat(StockItem.create(PRODUCT, 0).availableQuantity()).isZero();
    }

    @Test
    void rejectsNegativeInitialStock() {
        assertThatIllegalArgumentException().isThrownBy(() -> StockItem.create(PRODUCT, -1));
    }

    @Test
    void receivingGoodsIncreasesTheStock() {
        var item = StockItem.create(PRODUCT, 10);

        item.receive(5);

        assertThat(item.quantityOnHand()).isEqualTo(15);
        assertThat(item.availableQuantity()).isEqualTo(15);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -3})
    void receivedQuantityMustBePositive(int quantity) {
        var item = StockItem.create(PRODUCT, 10);

        assertThatIllegalArgumentException().isThrownBy(() -> item.receive(quantity));
    }

    @Test
    void reservingKeepsTheStockButLowersWhatIsAvailable() {
        var item = StockItem.create(PRODUCT, 10);

        item.reserve(ORDER_1, 3);
        item.reserve(ORDER_2, 4);

        assertThat(item.quantityOnHand()).isEqualTo(10);
        assertThat(item.reservedQuantity()).isEqualTo(7);
        assertThat(item.availableQuantity()).isEqualTo(3);
        assertThat(item.reservations()).containsExactly(new Reservation(ORDER_1, 3), new Reservation(ORDER_2, 4));
    }

    @Test
    void theLastUnitsCanBeReserved() {
        var item = StockItem.create(PRODUCT, 2);

        item.reserve(ORDER_1, 2);

        assertThat(item.availableQuantity()).isZero();
    }

    @Test
    void cannotReserveMoreThanIsAvailable() {
        var item = StockItem.create(PRODUCT, 5);
        item.reserve(ORDER_1, 4);

        assertThatExceptionOfType(InsufficientStockException.class)
                .isThrownBy(() -> item.reserve(ORDER_2, 2))
                .satisfies(e -> {
                    assertThat(e.requested()).isEqualTo(2);
                    assertThat(e.available()).isEqualTo(1);
                });
        assertThat(item.reservations()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void reservedQuantityMustBePositive(int quantity) {
        var item = StockItem.create(PRODUCT, 5);

        assertThatIllegalArgumentException().isThrownBy(() -> item.reserve(ORDER_1, quantity));
    }

    @Test
    void reservingTheSameOrderAgainChangesNothing() {
        var item = StockItem.create(PRODUCT, 5);

        item.reserve(ORDER_1, 3);
        item.reserve(ORDER_1, 3);

        assertThat(item.reservedQuantity()).isEqualTo(3);
        assertThat(item.reservations()).hasSize(1);
    }

    @Test
    void anOrderCannotChangeItsReservedQuantity() {
        var item = StockItem.create(PRODUCT, 5);
        item.reserve(ORDER_1, 3);

        assertThatExceptionOfType(ConflictingReservationException.class).isThrownBy(() -> item.reserve(ORDER_1, 2));
        assertThat(item.reservedQuantity()).isEqualTo(3);
    }

    @Test
    void releasingAReservationMakesTheUnitsAvailableAgain() {
        var item = StockItem.create(PRODUCT, 5);
        item.reserve(ORDER_1, 3);

        item.release(ORDER_1);

        assertThat(item.availableQuantity()).isEqualTo(5);
        assertThat(item.reservations()).isEmpty();
    }

    @Test
    void releasingAnUnknownReservationChangesNothing() {
        var item = StockItem.create(PRODUCT, 5);
        item.reserve(ORDER_1, 3);

        item.release(ORDER_2);
        item.release(ORDER_1);
        item.release(ORDER_1);

        assertThat(item.availableQuantity()).isEqualTo(5);
    }

    @Test
    void restoresStoredState() {
        var item = StockItem.restore(PRODUCT, 10, List.of(new Reservation(ORDER_1, 4)));

        assertThat(item.quantityOnHand()).isEqualTo(10);
        assertThat(item.availableQuantity()).isEqualTo(6);
        assertThat(item.reservations()).containsExactly(new Reservation(ORDER_1, 4));
    }

    @Test
    void storedStateCannotReserveMoreThanIsOnHand() {
        var reservations = List.of(new Reservation(ORDER_1, 4), new Reservation(ORDER_2, 7));

        assertThatIllegalArgumentException().isThrownBy(() -> StockItem.restore(PRODUCT, 10, reservations));
    }

    @Test
    void reservationsCannotBeChangedFromOutside() {
        var item = StockItem.create(PRODUCT, 10);
        item.reserve(ORDER_1, 1);

        var reservations = item.reservations();

        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> reservations.add(new Reservation(ORDER_2, 9)));
    }
}
