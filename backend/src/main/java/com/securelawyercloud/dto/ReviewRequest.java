package com.securelawyercloud.dto;
import jakarta.validation.constraints.*;
public record ReviewRequest(@NotBlank @Pattern(regexp="CA_[0-9]{3,}") String caseId,
    @Min(1) @Max(5) int rating,@NotBlank @Size(max=2000) String comment) { }
