package io.github.ucankucuk.saga.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PostalAddressTest {

    @Test
    void stripsTheFieldsAndUpperCasesTheCountry() {
        var address = new PostalAddress(" Ada Lovelace ", " Bağdat Cd. 1 ", " İstanbul ", " 34710 ", "tr");

        assertThat(address.recipient()).isEqualTo("Ada Lovelace");
        assertThat(address.street()).isEqualTo("Bağdat Cd. 1");
        assertThat(address.city()).isEqualTo("İstanbul");
        assertThat(address.postalCode()).isEqualTo("34710");
        assertThat(address.countryCode()).isEqualTo("TR");
    }

    @Test
    void rejectsBlankFields() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PostalAddress("", "Street 1", "City", "1", "TR"));
        assertThatIllegalArgumentException().isThrownBy(() -> new PostalAddress("Ada", " ", "City", "1", "TR"));
        assertThatIllegalArgumentException().isThrownBy(() -> new PostalAddress("Ada", "Street 1", null, "1", "TR"));
        assertThatIllegalArgumentException().isThrownBy(() -> new PostalAddress("Ada", "Street 1", "City", "", "TR"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "T", "TUR", "XX", "12"})
    void rejectsUnknownCountryCodes(String countryCode) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PostalAddress("Ada", "Street 1", "City", "1", countryCode));
    }

    @Test
    void rejectsFieldsLongerThan200Characters() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PostalAddress("Ada", "x".repeat(201), "City", "1", "TR"));
    }
}
