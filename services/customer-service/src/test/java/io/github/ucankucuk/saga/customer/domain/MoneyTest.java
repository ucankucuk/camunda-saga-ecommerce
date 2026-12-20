package io.github.ucankucuk.saga.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void normalizesTheScaleToTheCurrency() {
        var money = Money.of("19.9", "EUR");

        assertThat(money.amount()).isEqualByComparingTo("19.90");
        assertThat(money.amount().scale()).isEqualTo(2);
        assertThat(money.currency()).isEqualTo(Currency.getInstance("EUR"));
    }

    @Test
    void valuesWithTheSameAmountAndCurrencyAreEqual() {
        assertThat(Money.of("10", "TRY")).isEqualTo(Money.of("10.00", "TRY"));
    }

    @Test
    void convertsToMinorUnits() {
        assertThat(Money.of("19.99", "EUR").toMinorUnits()).isEqualTo(1999);
        assertThat(Money.of("500", "JPY").toMinorUnits()).isEqualTo(500);
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThatIllegalArgumentException().isThrownBy(() -> Money.of("-0.01", "EUR"));
    }

    @Test
    void rejectsMoreDecimalsThanTheCurrencyHas() {
        assertThatIllegalArgumentException().isThrownBy(() -> Money.of("1.999", "EUR"));
        assertThatIllegalArgumentException().isThrownBy(() -> Money.of("1.5", "JPY"));
    }

    @Test
    void rejectsMissingValues() {
        var eur = Currency.getInstance("EUR");
        assertThatNullPointerException().isThrownBy(() -> new Money(null, eur));
        assertThatNullPointerException().isThrownBy(() -> new Money(BigDecimal.ONE, null));
    }
}
