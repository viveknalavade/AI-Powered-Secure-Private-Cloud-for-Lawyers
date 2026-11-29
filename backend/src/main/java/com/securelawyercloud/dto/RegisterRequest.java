package com.securelawyercloud.dto;

import com.securelawyercloud.entity.ConsultationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record RegisterRequest(
    @NotBlank @Size(max=120) String fullName,
    @NotBlank @Email @Size(max=254) String email,
    @NotBlank @Pattern(regexp="^[6-9][0-9]{9}$", message="Enter a 10-digit Indian mobile number without +91") String phone,
    @NotBlank @Size(min=12, max=72) String password,
    @NotNull PublicRole role,
    @Valid LawyerDetails lawyer
) {
    public enum PublicRole { CLIENT, LAWYER }
    public record LawyerDetails(
        @NotBlank @Size(max=100) String barRegistrationNumber,
        @NotBlank @Size(max=100) String specialization,
        @NotNull @Min(0) @Max(80) Integer yearsOfExperience,
        @Size(max=500) String address,
        @Size(max=100) String city,
        @Size(max=100) String state,
        @Size(max=500) String languages,
        @Size(max=2000) String education,
        @Size(max=4000) String professionalExperience,
        @Size(max=2000) String biography,
        ConsultationType consultationType,
        @DecimalMin("0.00") @Digits(integer=8, fraction=2) BigDecimal consultationFee
    ) { }
    // Records otherwise print every field, including the password.
    @Override public String toString() { return "RegisterRequest[REDACTED]"; }
}
