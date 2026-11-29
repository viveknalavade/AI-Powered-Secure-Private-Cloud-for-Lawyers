package com.securelawyercloud.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity @Table(name="lawyer_reviews")
public class LawyerReview extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="lawyer_id",nullable=false,updatable=false)
    private Lawyer lawyer;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="client_id",nullable=false,updatable=false)
    private Client client;
    @NotBlank @Pattern(regexp="CA_[0-9]{3,}")
    @Column(name="case_id",length=12,nullable=false,unique=true,updatable=false)
    private String caseId;
    @Min(1) @Max(5) @Column(nullable=false) private int rating;
    @NotBlank @Size(max=2000) @Column(nullable=false,length=2000) private String comment;
    protected LawyerReview() { }
    public LawyerReview(Lawyer lawyer,Client client,String caseId,int rating,String comment) {
        this.lawyer=lawyer; this.client=client; this.caseId=caseId; this.rating=rating; this.comment=comment.strip();
    }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
}
