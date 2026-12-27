package io.github.ucankucuk.saga.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void readsMinorUnitsAsTheGrpcContractsSendThem() {
        assertThat(Money.ofMinorUnits(24990, "TRY")).isEqualTo(Money.of("249.90", "TRY"));
        assertThat(Money.ofMinorUnits(500, "JPY")).isEqualTo(Money.of("500", "JPY"));
    }

    @Test
    void addsAndMultiplies() {
        assertThat(Money.of("10.50", "TRY").times(3).plus(Money.of("0.50", "TRY")))
                .isEqualTo(Money.of("32.00", "TRY"));
    }

    @Test
    void doesNotAddDifferentCurrencies() {
        var lira = Money.of("1", "TRY");
        var euro = Money.of("1", "EUR");

        assertThatIllegalArgumentException().isThrownBy(() -> lira.plus(euro));
    }

    @Test
    void rejectsNegativeAmountsAndTooManyDecimals() {
        assertThatIllegalArgumentException().isThrownBy(() -> Money.of("-1", "TRY"));
        assertThatIllegalArgumentException().isThrownBy(() -> Money.of("1.001", "TRY"));
    }
}
