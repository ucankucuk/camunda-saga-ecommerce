package io.github.ucankucuk.saga.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailAddressTest {

    @Test
    void acceptsAnEmailAddress() {
        assertThat(new EmailAddress("ada@example.com").value()).isEqualTo("ada@example.com");
    }

    @Test
    void normalizesCaseAndSurroundingWhitespace() {
        assertThat(new EmailAddress("  Ada.Lovelace@Example.COM ").value()).isEqualTo("ada.lovelace@example.com");
    }

    @Test
    void addressesThatDifferOnlyInCaseAreEqual() {
        assertThat(new EmailAddress("ADA@example.com")).isEqualTo(new EmailAddress("ada@EXAMPLE.com"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(
            strings = {"   ", "ada", "ada@", "@example.com", "ada@example", "ada lovelace@example.com", "a@b@c.com"})
    void rejectsInvalidValues(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new EmailAddress(value));
    }

    @Test
    void rejectsAddressesLongerThan254Characters() {
        var tooLong = "a".repeat(64) + "@" + "b".repeat(186) + ".com";

        assertThatIllegalArgumentException().isThrownBy(() -> new EmailAddress(tooLong));
    }
}
