package com.securelawyercloud.repository;

import com.securelawyercloud.entity.Lawyer;
import com.securelawyercloud.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LawyerRepository extends JpaRepository<Lawyer, String> {
    Optional<Lawyer> findByUserId(String userId);
    boolean existsByBarRegistrationNumberIgnoreCase(String barRegistrationNumber);
    long countByVerificationStatus(VerificationStatus verificationStatus);
}
