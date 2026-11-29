package com.securelawyercloud.repository;
import com.securelawyercloud.entity.CaseDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CaseDocumentRepository extends JpaRepository<CaseDocument,String> {
    List<CaseDocument> findByLegalCaseIdOrderByCreatedAtDescIdDesc(String caseId);
    long countByLegalCaseId(String caseId);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select d from CaseDocument d where d.legalCase.id = :caseId")
    List<CaseDocument> lockedForCase(String caseId);
}
