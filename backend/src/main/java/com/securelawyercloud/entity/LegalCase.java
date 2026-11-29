package com.securelawyercloud.entity;

import com.securelawyercloud.dto.CaseSubmissionRequest;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Objects;

@Entity @Table(name="legal_cases")
public class LegalCase extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="client_id",nullable=false,updatable=false)
    private Client client;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="lawyer_id",nullable=false,updatable=false)
    private Lawyer lawyer;
    @Column(name="submission_key",nullable=false,length=36,updatable=false) private String submissionKey;
    @Column(nullable=false,length=200) private String title;
    @Column(nullable=false,length=100) private String category;
    @Column(nullable=false,columnDefinition="text") private String description;
    @Column(name="incident_date") private LocalDate incidentDate;
    @Column(nullable=false,length=300) private String location;
    @Column(name="additional_information",columnDefinition="text") private String additionalInformation;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private CaseStatus status=CaseStatus.SUBMITTED;
    @Column(name="decision_note",length=2000) private String decisionNote;
    public String getDecisionNote(){return decisionNote;}
    public void recordReviewStatus(CaseStatus status,String note){this.status=status;this.decisionNote=note;}
    protected LegalCase() { }
    public LegalCase(Client client,Lawyer lawyer,CaseSubmissionRequest request) {
        this.client=client;this.lawyer=lawyer;submissionKey=request.submissionKey();title=request.title();
        category=request.category();description=request.description();incidentDate=request.incidentDate();
        location=request.location();additionalInformation=request.additionalInformation();
    }
    public boolean matches(CaseSubmissionRequest r) {
        return lawyer.getId().equals(r.lawyerId()) && title.equals(r.title()) && category.equals(r.category())
            && description.equals(r.description()) && Objects.equals(incidentDate,r.incidentDate())
            && location.equals(r.location()) && Objects.equals(additionalInformation,r.additionalInformation());
    }
    public Client getClient(){return client;} public Lawyer getLawyer(){return lawyer;}
    public String getTitle(){return title;} public String getCategory(){return category;}
    public String getDescription(){return description;} public LocalDate getIncidentDate(){return incidentDate;}
    public String getLocation(){return location;} public String getAdditionalInformation(){return additionalInformation;}
    public CaseStatus getStatus(){return status;}
}
