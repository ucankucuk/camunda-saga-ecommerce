package io.github.ucankucuk.saga.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SkuTest {

    @Test
    void acceptsUpperCaseLettersDigitsAndDashes() {
        assertThat(new Sku("TSHIRT-RED-M").value()).isEqualTo("TSHIRT-RED-M");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"AB", "tshirt-red", "TSHIRT RED", "TSHIRT_RED", "A23456789012345678901234567890123"})
    void rejectsInvalidValues(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Sku(value));
    }
}
