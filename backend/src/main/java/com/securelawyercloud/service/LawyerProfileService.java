package com.securelawyercloud.service;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.exception.ApiException;
import com.securelawyercloud.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

@Service
public class LawyerProfileService {
    private final LawyerRepository lawyers;
    private final LawyerDirectoryRepository directory;
    private final ClientRepository clients;
    private final LawyerReviewRepository reviews;
    private final CompletedCaseEligibility eligibility;
    public LawyerProfileService(LawyerRepository lawyers,LawyerDirectoryRepository directory,ClientRepository clients,
            LawyerReviewRepository reviews,CompletedCaseEligibility eligibility) {
        this.lawyers=lawyers;this.directory=directory;this.clients=clients;this.reviews=reviews;this.eligibility=eligibility;
    }
    private Lawyer own(String userId) {
        return lawyers.findByUserId(userId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Lawyer profile not found."));
    }
    private static void version(Lawyer lawyer,long expected) {
        if(lawyer.getVersion()!=expected) throw new ApiException(HttpStatus.CONFLICT,"The profile changed. Reload it before saving.");
    }
    @Transactional(readOnly=true)
    public LawyerProfileResponse mine(String userId) { return directory.profile(own(userId).getId(),false); }
    @Transactional
    public LawyerProfileResponse update(String userId,LawyerProfileUpdate request) {
        var lawyer=own(userId); version(lawyer,request.version());
        boolean credentialsChanged=!Objects.equals(lawyer.getSpecialization(),request.specialization().strip())
            || lawyer.getYearsOfExperience()!=request.yearsOfExperience()
            || !Objects.equals(lawyer.getEducation(),request.education())
            || !Objects.equals(lawyer.getProfessionalExperience(),request.professionalExperience());
        lawyer.updatePractice(request.specialization().strip(),request.yearsOfExperience());
        lawyer.updateAddress(request.address(),request.city(),request.state());
        lawyer.updateProfessionalDetails(request.biography(),request.education(),request.professionalExperience(),request.languages());
        lawyer.updateConsultation(request.consultationType(),request.consultationFee(),request.available());
        if(credentialsChanged || lawyer.getVerificationStatus()==VerificationStatus.REJECTED)
            lawyer.setVerificationStatus(VerificationStatus.PENDING_VERIFICATION);
        lawyers.flush();
        return directory.profile(lawyer.getId(),false);
    }
    @Transactional
    public LawyerProfileResponse verify(String lawyerId,VerificationStatus status,long expected) {
        if(status==VerificationStatus.PENDING_VERIFICATION) throw new ApiException(HttpStatus.BAD_REQUEST,"Choose approve or reject.");
        var lawyer=lawyers.findById(lawyerId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Lawyer profile not found."));
        version(lawyer,expected); lawyer.setVerificationStatus(status); lawyers.flush();
        return directory.profile(lawyerId,false);
    }
    @Transactional
    public LawyerProfileResponse photo(String userId,long expected,byte[] normalizedPhoto) {
        var lawyer=own(userId); version(lawyer,expected);lawyer.setProfilePhoto(normalizedPhoto);lawyers.flush();
        return directory.profile(lawyer.getId(),false);
    }
    @Transactional(readOnly=true)
    public byte[] photo(String lawyerId,boolean publicView) {
        if(publicView) directory.profile(lawyerId,true);
        var lawyer=lawyers.findById(lawyerId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Photo not found."));
        if(lawyer.getProfilePhoto()==null) throw new ApiException(HttpStatus.NOT_FOUND,"Photo not found.");
        return lawyer.getProfilePhoto();
    }
    @Transactional(readOnly=true)
    public byte[] ownPhoto(String userId) { return photo(own(userId).getId(),false); }
    @Transactional
    public ReviewResponse review(String userId,String lawyerId,ReviewRequest request) {
        directory.profile(lawyerId,true);
        var client=clients.findByUserId(userId).orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN,"A client account is required."));
        if(!eligibility.mayReview(client.getId(),lawyerId,request.caseId()))
            throw new ApiException(HttpStatus.FORBIDDEN,"Reviews require a completed case with this lawyer. Case completion is not available yet.");
        if(reviews.existsByCaseId(request.caseId())) throw new ApiException(HttpStatus.CONFLICT,"This case has already been reviewed.");
        var review=reviews.saveAndFlush(new LawyerReview(lawyers.getReferenceById(lawyerId),client,request.caseId(),request.rating(),request.comment()));
        return new ReviewResponse(review.getId(),review.getRating(),review.getComment(),review.getCreatedAt());
    }
}
