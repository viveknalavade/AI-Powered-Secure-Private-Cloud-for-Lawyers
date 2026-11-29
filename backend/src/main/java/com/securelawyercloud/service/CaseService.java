package com.securelawyercloud.service;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import jakarta.persistence.*;

@Service
public class CaseService {
    private final ClientRepository clients; private final LegalCaseRepository cases; private final EntityManager em;
    private final CaseHistoryRepository history; private final NotificationService notifications;
    public CaseService(ClientRepository clients,LegalCaseRepository cases,EntityManager em,CaseHistoryRepository history,NotificationService notifications) {this.notifications=notifications;this.clients=clients;this.cases=cases;this.em=em;this.history=history;}
    @Transactional
    public Submission submit(String userId,CaseSubmissionRequest request) {
        var client=clients.findByUserId(userId).orElseThrow(()->new ApiException(HttpStatus.FORBIDDEN,"A client account is required."));
        // Serialize requests from the same client, including concurrent retries on multiple app instances.
        em.lock(client,LockModeType.PESSIMISTIC_WRITE);
        var existing=cases.findByClientIdAndSubmissionKey(client.getId(),request.submissionKey());
        if(existing.isPresent()) {
            if(!existing.get().matches(request)) throw new ApiException(HttpStatus.CONFLICT,"This submission was already used for different case details. Open My Cases before trying again.");
            return new Submission(CaseResponse.from(existing.get()),false);
        }
        var lawyer=em.find(Lawyer.class,request.lawyerId(),LockModeType.PESSIMISTIC_WRITE);
        if(lawyer==null) throw new ApiException(HttpStatus.NOT_FOUND,"The selected lawyer is not available for new cases.");
        em.lock(lawyer.getUser(),LockModeType.PESSIMISTIC_READ);
        if(!lawyer.getUser().isActive())
            throw new ApiException(HttpStatus.CONFLICT,"The selected lawyer is not available for new cases. Please choose another lawyer.");
        var saved=cases.saveAndFlush(new LegalCase(client,lawyer,request));
        history.saveAndFlush(new CaseHistory(saved.getId(),userId,CaseStatus.SUBMITTED,null));
        notifications.publish(lawyer.getUser().getId(),saved.getId(),null,"CASE_SUBMITTED:"+saved.getId(),"CASE_SUBMITTED","A new case was submitted for your review.");
        return new Submission(CaseResponse.from(saved),true);
    }
    @Transactional(readOnly=true)
    public CaseResponse detail(String userId,String id) {
        return CaseResponse.from(cases.findByIdAndClientUserId(id,userId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Case not found.")));
    }
    @Transactional(readOnly=true)
    public PageResponse<CaseListItem> list(String userId,int page,int size) {
        var result=cases.findByClientUserId(userId,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.desc("id"))));
        return PageResponse.of(result.getContent().stream().map(CaseListItem::from).toList(),page,size,result.getTotalElements());
    }
    public record Submission(CaseResponse item,boolean created) { }
}
