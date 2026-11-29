package com.securelawyercloud.entity;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="notifications")
public class Notification extends BaseEntity {
 @Column(name="recipient_id",nullable=false,length=12,updatable=false) private String recipientId;
 @Column(name="case_id",nullable=false,length=12,updatable=false) private String caseId;
 @Column(name="meeting_id",length=12,updatable=false) private String meetingId;
 @Column(name="event_key",nullable=false,length=120,updatable=false) private String eventKey;
 @Column(nullable=false,length=40,updatable=false) private String type;
 @Column(nullable=false,length=250,updatable=false) private String message;
 @Column(name="read_at") private Instant readAt;
 protected Notification(){}
 public Notification(String recipient,String caseId,String meetingId,String eventKey,String type,String message){this.recipientId=recipient;this.caseId=caseId;this.meetingId=meetingId;this.eventKey=eventKey;this.type=type;this.message=message;}
 public String getRecipientId(){return recipientId;}public String getCaseId(){return caseId;}public String getMeetingId(){return meetingId;}public String getType(){return type;}public String getMessage(){return message;}public Instant getReadAt(){return readAt;}
 public void markRead(){if(readAt==null)readAt=Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);}
}
