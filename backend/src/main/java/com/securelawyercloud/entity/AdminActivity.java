package com.securelawyercloud.entity;
import jakarta.persistence.*;
@Entity @Table(name="admin_activity")
public class AdminActivity extends BaseEntity {
 @Column(name="actor_id",nullable=false,length=12,updatable=false) private String actorId;
 @Column(name="target_id",nullable=false,length=12,updatable=false) private String targetId;
 @Column(nullable=false,length=40,updatable=false) private String action;
 @Column(nullable=false,length=300,updatable=false) private String reason;
 protected AdminActivity(){}
 public AdminActivity(String actor,String target,String action,String reason){actorId=actor;targetId=target;this.action=action;this.reason=reason;}
 public String getActorId(){return actorId;}public String getTargetId(){return targetId;}public String getAction(){return action;}public String getReason(){return reason;}
}
