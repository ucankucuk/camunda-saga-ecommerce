package io.github.ucankucuk.saga.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IdempotencyKeyTest {

    @Test
    void stripsWhitespace() {
        assertThat(new IdempotencyKey("  checkout-42 ").value()).isEqualTo("checkout-42");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsBlankKeys(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new IdempotencyKey(value));
    }

    @Test
    void rejectsTooLongKeys() {
        var tooLong = "k".repeat(101);

        assertThatIllegalArgumentException().isThrownBy(() -> new IdempotencyKey(tooLong));
    }
}
