package com.securelawyercloud.dto;

import com.securelawyercloud.entity.*;
import java.time.*;

public record CaseResponse(String id,String lawyerId,String lawyerName,String specialization,String title,String category,
    String description,LocalDate incidentDate,String location,String additionalInformation,CaseStatus status,
    Instant createdAt,Instant updatedAt) {
    public static CaseResponse from(LegalCase c) {
        var l=c.getLawyer();
        return new CaseResponse(c.getId(),l.getId(),l.getUser().getFullName(),l.getSpecialization(),c.getTitle(),c.getCategory(),
            c.getDescription(),c.getIncidentDate(),c.getLocation(),c.getAdditionalInformation(),c.getStatus(),c.getCreatedAt(),c.getUpdatedAt());
    }
}
