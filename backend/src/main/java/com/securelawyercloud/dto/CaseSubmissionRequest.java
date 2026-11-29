package com.securelawyercloud.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CaseSubmissionRequest(
    @NotBlank @Pattern(regexp="LI_[0-9]{2,}") @Size(max=32) String lawyerId,
    @NotBlank @Pattern(regexp="[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}") String submissionKey,
    @NotBlank @Size(max=200) String title,
    @NotBlank @Size(max=100) String category,
    @NotBlank @Size(min=20,max=15000) String description,
    @PastOrPresent LocalDate incidentDate,
    @NotBlank @Size(max=300) String location,
    @Size(max=5000) String additionalInformation
) {
    public CaseSubmissionRequest {
        title=trim(title); category=trim(category); description=trim(description);
        location=trim(location); additionalInformation=trim(additionalInformation);
        if (additionalInformation!=null && additionalInformation.isEmpty()) additionalInformation=null;
    }
    private static String trim(String value) { return value==null?null:value.strip(); }
}
