package com.securelawyercloud.dto;
import com.securelawyercloud.entity.CaseDocument;
import java.time.Instant;
public record DocumentResponse(String id,String caseId,String fileName,String mediaType,long fileSize,String encryptionStatus,Instant uploadedAt) {
    public static DocumentResponse from(CaseDocument d){return new DocumentResponse(d.getId(),d.getLegalCase().getId(),d.getOriginalFileName(),d.getMediaType(),d.getFileSize(),d.getEncryptionStatus(),d.getCreatedAt());}
}
