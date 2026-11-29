package com.securelawyercloud.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
@Entity @Table(name="case_summaries")
public class CaseSummary extends BaseEntity {
 @Column(name="case_id",nullable=false,unique=true,length=12) private String caseId;
 @Column(name="request_key",nullable=false,length=36) private String requestKey;
 @Column(nullable=false,length=16) private String state;
 @Column(name="started_at",nullable=false) private Instant startedAt;
 @Column(name="completed_at") private Instant completedAt;
 @Column(name="source_hash",columnDefinition="char(64)") private String sourceHash;
 @Column(name="encrypted_result",columnDefinition="mediumblob") private byte[] encryptedResult;
 @Column(length=12) private byte[] nonce;
 @Column(name="key_id",length=32) private String keyId;
 @Column(length=100) private String model;
 protected CaseSummary(){}
 public CaseSummary(String caseId){this.caseId=caseId;}
 public void start(String requestKey){this.requestKey=requestKey;state="RUNNING";startedAt=Instant.now();}
 public void fail(){state="FAILED";}
 public void complete(byte[] encrypted,byte[] nonce,String keyId,String hash,String model){encryptedResult=encrypted;this.nonce=nonce;this.keyId=keyId;sourceHash=hash;this.model=model;completedAt=Instant.now();state="COMPLETE";}
 public byte[] aad(){return ("SLC-ANALYSIS-v1\n"+getId()+"\n"+caseId).getBytes(StandardCharsets.UTF_8);}
 public String getCaseId(){return caseId;}public String getRequestKey(){return requestKey;}public String getState(){return state;}
 public Instant getStartedAt(){return startedAt;}public Instant getCompletedAt(){return completedAt;}public String getSourceHash(){return sourceHash;}
 public byte[] getEncryptedResult(){return encryptedResult;}public byte[] getNonce(){return nonce;}public String getKeyId(){return keyId;}public String getModel(){return model;}
}
