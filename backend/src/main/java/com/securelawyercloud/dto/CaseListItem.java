package com.securelawyercloud.dto;

import com.securelawyercloud.entity.*;
import java.time.Instant;

public record CaseListItem(String id,String title,String category,String lawyerName,String specialization,
    CaseStatus status,Instant createdAt,Instant updatedAt) {
    public static CaseListItem from(LegalCase c) {
        return new CaseListItem(c.getId(),c.getTitle(),c.getCategory(),c.getLawyer().getUser().getFullName(),
            c.getLawyer().getSpecialization(),c.getStatus(),c.getCreatedAt(),c.getUpdatedAt());
    }
}
