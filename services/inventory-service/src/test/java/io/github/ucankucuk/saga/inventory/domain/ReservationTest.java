package io.github.ucankucuk.saga.inventory.domain;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.Test;

class ReservationTest {

    @Test
    void quantityMustBePositive() {
        var order = OrderId.newId();

        assertThatIllegalArgumentException().isThrownBy(() -> new Reservation(order, 0));
    }

    @Test
    void belongsToAnOrder() {
        assertThatNullPointerException().isThrownBy(() -> new Reservation(null, 1));
    }
}
