package com.securelawyercloud.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="meetings")
public class Meeting extends BaseEntity {
 public enum Type { ONLINE, OFFLINE }
 public enum Status { PROPOSED, CONFIRMED, RESCHEDULE_REQUESTED, CANCELLED }
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="case_id",nullable=false,updatable=false) private LegalCase legalCase;
 @Column(name="request_key",nullable=false,length=36,updatable=false) private String requestKey;
 @Column(name="starts_at",nullable=false) private Instant startsAt;
 @Column(name="ends_at",nullable=false) private Instant endsAt;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) private Type type;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private Status status=Status.PROPOSED;
 @Column(nullable=false,length=500) private String destination;
 @Column(length=2000) private String notes;
 @Column(name="response_note",length=1000) private String responseNote;
 protected Meeting(){}
 public Meeting(LegalCase c,String key){legalCase=c;requestKey=key;}
 public void schedule(Instant start,int duration,Type type,String destination,String notes){this.startsAt=start;this.endsAt=start.plusSeconds(duration*60L);this.type=type;this.destination=destination;this.notes=notes;this.status=Status.PROPOSED;this.responseNote=null;}
 public void respond(Status status,String note){this.status=status;this.responseNote=note;}
 public LegalCase getLegalCase(){return legalCase;}public String getRequestKey(){return requestKey;}public Instant getStartsAt(){return startsAt;}public Instant getEndsAt(){return endsAt;}public Type getType(){return type;}public Status getStatus(){return status;}public String getDestination(){return destination;}public String getNotes(){return notes;}public String getResponseNote(){return responseNote;}
}
