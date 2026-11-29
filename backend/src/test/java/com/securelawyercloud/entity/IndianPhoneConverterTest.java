package com.securelawyercloud.entity;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class IndianPhoneConverterTest {
    private final IndianPhoneConverter converter = new IndianPhoneConverter();

    @Test void roundTripsNumbersAboveIntegerRange() {
        for (String phone : new String[]{"6000000000", "9876543210", "9999999999"}) {
            assertThat(converter.convertToEntityAttribute(converter.convertToDatabaseColumn(phone)))
                .isEqualTo(phone);
        }
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    @Test void rejectsCountryCodesWrongLengthsAndNonDigits() {
        for (String phone : new String[]{"+919876543210", "919876543210", "1234567890", "987654321",
                "98765432100", "0987654321", "98765abc10", "9876543210 ", ""}) {
            assertThatThrownBy(() -> converter.convertToDatabaseColumn(phone))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
