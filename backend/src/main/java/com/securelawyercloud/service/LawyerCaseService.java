package com.securelawyercloud.service;

import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.dto.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Service
public class LawyerCaseService {
    private final NotificationService notifications;private final LegalCaseRepository cases;private final CaseHistoryRepository history;private final JdbcTemplate jdbc;private final EntityManager em;
    public LawyerCaseService(LegalCaseRepository cases,CaseHistoryRepository history,JdbcTemplate jdbc,EntityManager em,NotificationService notifications){this.notifications=notifications;this.cases=cases;this.history=history;this.jdbc=jdbc;this.em=em;}
    private static ApiException missing(){return new ApiException(HttpStatus.NOT_FOUND,"Case not found.");}
    @Transactional(readOnly=true)
    public PageResponse<Summary> list(String userId,CaseStatus status,int page,int size){
        var result=cases.assigned(userId,status,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.desc("id"))));
        return PageResponse.of(result.getContent().stream().map(Summary::from).toList(),page,size,result.getTotalElements());
    }
    @Transactional(readOnly=true)
    public Detail detail(String userId,String id){return Detail.from(cases.findByIdAndLawyerUserId(id,userId).orElseThrow(LawyerCaseService::missing));}
    @Transactional(readOnly=true)
    public Stats stats(String userId){
        return jdbc.queryForObject("""
            SELECT COUNT(*) total,COALESCE(SUM(c.status IN ('SUBMITTED','UNDER_REVIEW','AI_ANALYZED')),0) pending,
            COALESCE(SUM(c.status IN ('ACCEPTED','MEETING_SCHEDULED','IN_PROGRESS')),0) active,
            COALESCE(SUM(c.status='CLOSED'),0) completed,COALESCE(SUM(c.status='REJECTED'),0) rejected,COUNT(DISTINCT c.client_id) clients
            FROM legal_cases c JOIN lawyers l ON l.id=c.lawyer_id WHERE l.user_id=?
            """,(rs,n)->new Stats(rs.getLong("total"),rs.getLong("pending"),rs.getLong("active"),rs.getLong("completed"),rs.getLong("rejected"),rs.getLong("clients")),userId);
    }
    @Transactional
    public Detail act(String userId,String id,Action action,long expected,String note){
        var c=cases.lockedAssigned(id,userId).orElseThrow(LawyerCaseService::missing);
        if(c.getVersion()!=expected)throw new ApiException(HttpStatus.CONFLICT,"The case changed. Reload it before acting.");
        CaseStatus current=c.getStatus(),next;
        if(action==Action.START_REVIEW){
            if(current!=CaseStatus.SUBMITTED)throw invalid();next=CaseStatus.UNDER_REVIEW;note=null;
        }else{
            if(!Set.of(CaseStatus.SUBMITTED,CaseStatus.UNDER_REVIEW,CaseStatus.AI_ANALYZED).contains(current))throw invalid();
            if(action==Action.ACCEPT){
                em.refresh(c.getLawyer(),LockModeType.PESSIMISTIC_READ);
                next=CaseStatus.ACCEPTED;
            }else next=CaseStatus.REJECTED;
        }
        note=note==null || note.isBlank()?null:note.strip();c.recordReviewStatus(next,note);cases.flush();
        history.saveAndFlush(new CaseHistory(c.getId(),userId,next,note));
        if(next==CaseStatus.ACCEPTED||next==CaseStatus.REJECTED)notifications.publish(c.getClient().getUser().getId(),id,null,"CASE_"+next+":"+id,"CASE_"+next,next==CaseStatus.ACCEPTED?"Your lawyer accepted your case.":"Your lawyer declined your case. Open the case to review the decision.");
        return Detail.from(c);
    }
    private ApiException invalid(){return new ApiException(HttpStatus.CONFLICT,"This case no longer allows that action.");}
    @Transactional(readOnly=true)
    public List<Event> history(String userId,String id){
        var c=cases.findById(id).orElseThrow(LawyerCaseService::missing);
        if(!c.getClient().getUser().getId().equals(userId)&&!c.getLawyer().getUser().getId().equals(userId))throw missing();
        return history.findByCaseIdOrderByCreatedAtAscIdAsc(id).stream().map(h->new Event(h.getId(),h.getStatus(),h.getNote(),h.getCreatedAt())).toList();
    }
    public enum Action{START_REVIEW,ACCEPT,REJECT}
    public record Stats(long total,long pending,long active,long completed,long rejected,long clients){}
    public record Event(String id,CaseStatus status,String note,Instant createdAt){}
    public record Summary(String id,String title,String category,String clientName,CaseStatus status,Instant createdAt,Instant updatedAt){
        static Summary from(LegalCase c){return new Summary(c.getId(),c.getTitle(),c.getCategory(),c.getClient().getUser().getFullName(),c.getStatus(),c.getCreatedAt(),c.getUpdatedAt());}
    }
    public record Detail(CaseResponse caseDetails,String clientName,String clientEmail,String clientPhone,long version){
        static Detail from(LegalCase c){var u=c.getClient().getUser();return new Detail(CaseResponse.from(c),u.getFullName(),u.getEmail(),u.getPhone(),c.getVersion());}
    }
}
