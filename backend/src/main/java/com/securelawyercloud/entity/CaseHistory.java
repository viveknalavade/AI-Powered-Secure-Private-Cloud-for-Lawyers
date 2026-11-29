package com.securelawyercloud.entity;
import jakarta.persistence.*;
@Entity @Table(name="case_history")
public class CaseHistory extends BaseEntity {
    @Column(name="case_id",nullable=false,length=12,updatable=false) private String caseId;
    @Column(name="actor_id",nullable=false,length=12,updatable=false) private String actorId;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30,updatable=false) private CaseStatus status;
    @Column(length=2000,updatable=false) private String note;
    protected CaseHistory(){}
    public CaseHistory(String caseId,String actorId,CaseStatus status,String note){this.caseId=caseId;this.actorId=actorId;this.status=status;this.note=note;}
    public CaseStatus getStatus(){return status;} public String getNote(){return note;}
}
