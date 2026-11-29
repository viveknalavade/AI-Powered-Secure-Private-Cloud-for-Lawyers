package com.securelawyercloud.repository;
import com.securelawyercloud.entity.LawyerReview;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LawyerReviewRepository extends JpaRepository<LawyerReview,String> {
    boolean existsByCaseId(String caseId);
}
