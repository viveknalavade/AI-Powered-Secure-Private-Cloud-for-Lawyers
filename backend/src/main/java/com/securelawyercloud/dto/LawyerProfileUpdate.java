package com.securelawyercloud.dto;
import com.securelawyercloud.entity.ConsultationType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record LawyerProfileUpdate(@NotNull @Min(0) Long version,
    @NotBlank @Size(max=100) String specialization,@Min(0) @Max(80) int yearsOfExperience,
    @Size(max=500) String address,@Size(max=100) String city,@Size(max=100) String state,
    @Size(max=500) String languages,@Size(max=2000) String education,
    @Size(max=4000) String professionalExperience,@Size(max=2000) String biography,
    @NotNull ConsultationType consultationType,@DecimalMin("0.00") @Digits(integer=8,fraction=2) BigDecimal consultationFee,
    boolean available) { }
