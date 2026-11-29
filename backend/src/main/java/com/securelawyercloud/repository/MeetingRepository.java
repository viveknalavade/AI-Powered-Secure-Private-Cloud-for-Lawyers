package com.securelawyercloud.repository;
import com.securelawyercloud.entity.Meeting;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import java.util.*;import java.time.Instant;
public interface MeetingRepository extends JpaRepository<Meeting,String> {
 Optional<Meeting> findByLegalCaseIdAndRequestKey(String caseId,String key);
 @Query("select m from Meeting m where (m.legalCase.lawyer.user.id=:user or m.legalCase.client.user.id=:user) and (:caseId is null or m.legalCase.id=:caseId) and (:upcoming=false or (m.startsAt>:now and m.status<>com.securelawyercloud.entity.Meeting$Status.CANCELLED))")
 Page<Meeting> visible(String user,String caseId,boolean upcoming,Instant now,Pageable pageable);
 @Query("select count(m) from Meeting m where m.status<>com.securelawyercloud.entity.Meeting$Status.CANCELLED and m.startsAt<:end and m.endsAt>:start and (:exclude is null or m.id<>:exclude) and (m.legalCase.lawyer.user.id=:lawyer or m.legalCase.client.user.id=:client)")
 long conflicts(String lawyer,String client,Instant start,Instant end,String exclude);
 @Query("select count(m) from Meeting m where m.legalCase.id=:caseId and m.status<>com.securelawyercloud.entity.Meeting$Status.CANCELLED and m.endsAt>:now")
 long active(String caseId,Instant now);
}
