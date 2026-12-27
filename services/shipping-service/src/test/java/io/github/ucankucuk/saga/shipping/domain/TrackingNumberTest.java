package io.github.ucankucuk.saga.shipping.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TrackingNumberTest {

    @Test
    void acceptsACarrierPrefixAndDigits() {
        assertThat(new TrackingNumber("SAGA-0012345678").value()).isEqualTo("SAGA-0012345678");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"SAGA-123", "saga-0012345678", "0012345678", "SAGA_0012345678"})
    void rejectsInvalidValues(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new TrackingNumber(value));
    }
}
