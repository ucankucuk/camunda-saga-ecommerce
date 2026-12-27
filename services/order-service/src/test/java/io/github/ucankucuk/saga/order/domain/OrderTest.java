package io.github.ucankucuk.saga.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OrderTest {

    private static final IdempotencyKey KEY = new IdempotencyKey("checkout-1");
    private static final CustomerId CUSTOMER = CustomerId.newId();
    private static final PostalAddress ADDRESS =
            new PostalAddress("Ada Lovelace", "Bağdat Cd. 1", "İstanbul", "34710", "TR");
    private static final ProductId KEYBOARD = ProductId.newId();
    private static final ProductId MOUSE = ProductId.newId();

    private static OrderLine line(ProductId product, String price, int quantity) {
        return new OrderLine(product, "SKU-" + quantity, "Product", Money.of(price, "TRY"), quantity);
    }

    private static Order newOrder() {
        return Order.place(KEY, CUSTOMER, ADDRESS, List.of(line(KEYBOARD, "1299.90", 1), line(MOUSE, "250.00", 2)));
    }

    @Test
    void aNewOrderIsPendingUntilTheSagaDecides() {
        var order = newOrder();

        assertThat(order.id()).isNotNull();
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.rejectionReason()).isEmpty();
        assertThat(order.lines()).hasSize(2);
    }

    @Test
    void theTotalIsTheSumOfTheLines() {
        assertThat(newOrder().total()).isEqualTo(Money.of("1799.90", "TRY"));
    }

    @Test
    void aLineNeedsAPositiveQuantity() {
        assertThatIllegalArgumentException().isThrownBy(() -> line(KEYBOARD, "1", 0));
    }

    @Test
    void anOrderNeedsLinesForDifferentProductsInOneCurrency() {
        List<OrderLine> none = List.of();
        var twice = List.of(line(KEYBOARD, "1", 1), line(KEYBOARD, "1", 2));
        var mixed = List.of(line(KEYBOARD, "1", 1), new OrderLine(MOUSE, "SKU", "Mouse", Money.of("1", "EUR"), 1));

        assertThatIllegalArgumentException().isThrownBy(() -> Order.place(KEY, CUSTOMER, ADDRESS, none));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.place(KEY, CUSTOMER, ADDRESS, twice));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.place(KEY, CUSTOMER, ADDRESS, mixed));
    }

    @Test
    void recognisesTheSameRequest() {
        var order = newOrder();

        assertThat(order.isSameRequest(CUSTOMER, Map.of(KEYBOARD, 1, MOUSE, 2))).isTrue();
        assertThat(order.isSameRequest(CUSTOMER, Map.of(KEYBOARD, 1))).isFalse();
        assertThat(order.isSameRequest(CustomerId.newId(), Map.of(KEYBOARD, 1, MOUSE, 2)))
                .isFalse();
    }

    @Test
    void confirmingIsIdempotent() {
        var order = newOrder();

        order.confirm();
        order.confirm();

        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void rejectingKeepsTheFirstReason() {
        var order = newOrder();

        order.reject("out of stock");
        order.reject("payment declined");

        assertThat(order.status()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.rejectionReason()).contains("out of stock");
    }

    @Test
    void aRejectionNeedsAReason() {
        var order = newOrder();

        assertThatIllegalArgumentException().isThrownBy(() -> order.reject(" "));
    }

    @Test
    void theOutcomeCannotChangeOnceDecided() {
        var confirmed = newOrder();
        confirmed.confirm();
        var rejected = newOrder();
        rejected.reject("out of stock");

        assertThatExceptionOfType(IllegalOrderStateException.class)
                .isThrownBy(() -> confirmed.reject("too late"))
                .withMessageContaining("CONFIRMED");
        assertThatExceptionOfType(IllegalOrderStateException.class).isThrownBy(rejected::confirm);
    }

    @Test
    void storedStateMustBeConsistent() {
        var id = OrderId.newId();
        var lines = List.of(line(KEYBOARD, "1", 1));

        assertThat(Order.restore(id, KEY, CUSTOMER, ADDRESS, lines, OrderStatus.REJECTED, "out of stock")
                        .rejectionReason())
                .contains("out of stock");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Order.restore(id, KEY, CUSTOMER, ADDRESS, lines, OrderStatus.REJECTED, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Order.restore(id, KEY, CUSTOMER, ADDRESS, lines, OrderStatus.PENDING, "why"));
    }
}
