package com.securelawyercloud.service;
import org.springframework.stereotype.Component;

@Component
public class PendingCaseEligibility implements CompletedCaseEligibility {
    @Override public boolean mayReview(String clientId,String lawyerId,String caseId) {
        return false; // Fail closed until actual case completion can be verified.
    }
}
