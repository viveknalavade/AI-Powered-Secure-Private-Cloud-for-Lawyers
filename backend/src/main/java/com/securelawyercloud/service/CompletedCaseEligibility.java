package com.securelawyercloud.service;

/** Implement against the real CLOSED case and its assigned client/lawyer in the case phase.
 * Case identifiers supplied by a client never constitute evidence of eligibility.
 */
public interface CompletedCaseEligibility {
    boolean mayReview(String clientId,String lawyerId,String caseId);
}
