package com.securelawyercloud.repository;
import com.securelawyercloud.entity.CaseSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CaseSummaryRepository extends JpaRepository<CaseSummary,String>{Optional<CaseSummary> findByCaseId(String caseId);}
