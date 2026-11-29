package com.securelawyercloud.repository;
import com.securelawyercloud.entity.CaseHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CaseHistoryRepository extends JpaRepository<CaseHistory,String>{List<CaseHistory> findByCaseIdOrderByCreatedAtAscIdAsc(String caseId);}
