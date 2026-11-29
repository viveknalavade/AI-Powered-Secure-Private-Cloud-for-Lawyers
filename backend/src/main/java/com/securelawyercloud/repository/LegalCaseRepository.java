package com.securelawyercloud.repository;

import com.securelawyercloud.entity.LegalCase;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import java.util.Optional;

public interface LegalCaseRepository extends JpaRepository<LegalCase,String> {
    @EntityGraph(attributePaths={"client","client.user","lawyer","lawyer.user"})
    Optional<LegalCase> findByIdAndLawyerUserId(String id,String userId);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from LegalCase c where c.id=:id and c.lawyer.user.id=:userId")
    Optional<LegalCase> lockedAssigned(String id,String userId);
    @EntityGraph(attributePaths={"client","client.user"})
    @Query("select c from LegalCase c where c.lawyer.user.id=:userId and (:status is null or c.status=:status)")
    Page<LegalCase> assigned(String userId,com.securelawyercloud.entity.CaseStatus status,Pageable pageable);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_READ)
    Optional<LegalCase> findByClientIdAndSubmissionKey(String clientId,String submissionKey);
    @EntityGraph(attributePaths={"lawyer","lawyer.user"})
    Optional<LegalCase> findByIdAndClientUserId(String id,String userId);
    @EntityGraph(attributePaths={"lawyer","lawyer.user"})
    Page<LegalCase> findByClientUserId(String userId,Pageable pageable);
}
