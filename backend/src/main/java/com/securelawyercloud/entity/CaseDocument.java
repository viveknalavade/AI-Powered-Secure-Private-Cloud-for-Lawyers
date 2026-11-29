package com.securelawyercloud.entity;

import jakarta.persistence.*;
import java.nio.charset.StandardCharsets;

@Entity @Table(name="documents")
public class CaseDocument extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="case_id",nullable=false,updatable=false) private LegalCase legalCase;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="uploaded_by",nullable=false,updatable=false) private Client uploadedBy;
    @Column(name="original_file_name",nullable=false,length=180) private String originalFileName;
    @Column(name="storage_name",nullable=false,length=40,unique=true) private String storageName;
    @Column(name="media_type",nullable=false,length=100) private String mediaType;
    @Column(name="file_size",nullable=false) private long fileSize;
    @Column(nullable=false,length=64,columnDefinition="char(64)") private String checksum;
    @Column(nullable=false,length=12) private byte[] nonce;
    @Column(name="key_id",nullable=false,length=32) private String keyId;
    @Column(name="encryption_status",nullable=false,length=30) private String encryptionStatus="AES_256_GCM";
    protected CaseDocument() { }
    public CaseDocument(LegalCase c,String name,String storage,String type,long size,String checksum,byte[] nonce,String keyId) {
        legalCase=c;uploadedBy=c.getClient();originalFileName=name;storageName=storage;mediaType=type;fileSize=size;
        this.checksum=checksum;this.nonce=nonce.clone();this.keyId=keyId;
    }
    public byte[] authenticatedMetadata() {
        return String.join("\n","SLC-DOCUMENT-v1",getId(),legalCase.getId(),uploadedBy.getId(),originalFileName,
            storageName,mediaType,Long.toString(fileSize),checksum,keyId,encryptionStatus).getBytes(StandardCharsets.UTF_8);
    }
    public LegalCase getLegalCase(){return legalCase;} public String getOriginalFileName(){return originalFileName;}
    public String getStorageName(){return storageName;} public String getMediaType(){return mediaType;}
    public long getFileSize(){return fileSize;} public String getChecksum(){return checksum;}
    public byte[] getNonce(){return nonce.clone();} public String getKeyId(){return keyId;}
    public String getEncryptionStatus(){return encryptionStatus;}
}
