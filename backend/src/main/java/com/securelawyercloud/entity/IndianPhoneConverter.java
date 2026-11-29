package com.securelawyercloud.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Keep the HTTP contact field textual; persist Indian mobile numbers as BIGINT. */
@Converter
public class IndianPhoneConverter implements AttributeConverter<String, Long> {
    @Override
    public Long convertToDatabaseColumn(String phone) {
        if (phone == null) return null;
        if (!phone.matches("[6-9][0-9]{9}")) {
            throw new IllegalArgumentException("Enter a 10-digit Indian mobile number without +91");
        }
        return Long.valueOf(phone);
    }

    @Override
    public String convertToEntityAttribute(Long phone) {
        return phone == null ? null : phone.toString();
    }
}
