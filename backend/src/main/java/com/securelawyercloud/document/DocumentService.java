package com.securelawyercloud.document;

import com.securelawyercloud.dto.DocumentResponse;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.exception.ApiException;
import com.securelawyercloud.repository.*;
import jakarta.persistence.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.io.IOException;

@Service
public class DocumentService {
    private static final org.slf4j.Logger audit=org.slf4j.LoggerFactory.getLogger(DocumentService.class);
    private final LegalCaseRepository cases;private final CaseDocumentRepository documents;
    private final DocumentValidator validator;private final DocumentCipher cipher;private final EncryptedDocumentStore store;private final EntityManager em;
    public DocumentService(LegalCaseRepository cases,CaseDocumentRepository documents,DocumentValidator validator,DocumentCipher cipher,EncryptedDocumentStore store,EntityManager em){
        this.cases=cases;this.documents=documents;this.validator=validator;this.cipher=cipher;this.store=store;this.em=em;
    }
    private LegalCase authorized(String userId,String caseId,boolean upload){
        var c=cases.findById(caseId).orElseThrow(DocumentService::missing);
        boolean owner=c.getClient().getUser().getId().equals(userId);
        boolean assigned=c.getLawyer().getUser().getId().equals(userId);
        if(!owner && (upload || !assigned))throw missing();
        return c;
    }
    private static ApiException missing(){return new ApiException(HttpStatus.NOT_FOUND,"Case or document not found.");}
    @Transactional(readOnly=true)
    public List<DocumentResponse> list(String userId,String caseId){authorized(userId,caseId,false);return documents.findByLegalCaseIdOrderByCreatedAtDescIdDesc(caseId).stream().map(DocumentResponse::from).toList();}
    @Transactional
    public List<DocumentResponse> upload(String userId,String caseId,List<MultipartFile> files){
        var c=authorized(userId,caseId,true);em.lock(c,LockModeType.PESSIMISTIC_WRITE);
        if(c.getStatus()==CaseStatus.CLOSED || c.getStatus()==CaseStatus.REJECTED)throw new ApiException(HttpStatus.CONFLICT,"Documents cannot be added to a closed or rejected case.");
        if(files==null || files.isEmpty() || files.size()>5 || files.stream().mapToLong(MultipartFile::getSize).sum()>20L*1024*1024)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Upload 1–5 files at a time, up to 20 MB total.");
        if(documents.lockedForCase(caseId).size()+files.size()>50)throw new ApiException(HttpStatus.CONFLICT,"A case can contain up to 50 documents.");
        var validated=new ArrayList<DocumentValidator.Validated>();var result=new ArrayList<DocumentResponse>();
        try {
            for(var file:files)validated.add(validator.validate(file));
            for(var file:validated){
                String storageName=UUID.randomUUID()+".enc";
                var d=documents.saveAndFlush(new CaseDocument(c,file.name(),storageName,file.mediaType(),file.bytes().length,
                    DocumentCipher.checksum(file.bytes()),cipher.nonce(),cipher.keyId()));
                // Only ciphertext reaches the filesystem, including failed transactions.
                byte[] encrypted=cipher.encrypt(file.bytes(),d.getNonce(),d.authenticatedMetadata());
                store.write(storageName,encrypted);
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
                    @Override public void afterCompletion(int status){
                        if(status==STATUS_ROLLED_BACK){try{store.removeRollback(storageName);}catch(IOException ignored){audit.error("DOCUMENT_ROLLBACK_CLEANUP_FAILED documentId={}",d.getId());}}
                        // On an unknown transaction outcome retain ciphertext for reconciliation.
                        if(status==STATUS_COMMITTED)audit.info("DOCUMENT_UPLOADED documentId={} caseId={} actorId={}",d.getId(),caseId,userId);
                    }
                });
                result.add(DocumentResponse.from(d));
            }
            return result;
        }catch(IOException e){throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Document storage is unavailable. No files in this batch were saved. Please retry.");}
        finally{for(var file:validated)Arrays.fill(file.bytes(),(byte)0);}
    }
    @Transactional(readOnly=true)
    public Download download(String userId,String documentId){
        var d=documents.findById(documentId).orElseThrow(DocumentService::missing);
        authorized(userId,d.getLegalCase().getId(),false);
        byte[] plain=null;
        try {
            plain=cipher.decrypt(store.read(d.getStorageName(),d.getFileSize()+16),d.getNonce(),d.authenticatedMetadata(),d.getKeyId());
            if(plain.length!=d.getFileSize() || !DocumentCipher.matchesChecksum(plain,d.getChecksum()))throw new SecurityException();
            audit.info("DOCUMENT_ACCESSED documentId={} actorId={}",d.getId(),userId);
            return new Download(d.getOriginalFileName(),d.getMediaType(),plain);
        }catch(IOException|SecurityException e){if(plain!=null)Arrays.fill(plain,(byte)0);
            audit.warn("DOCUMENT_INTEGRITY_OR_STORAGE_FAILURE documentId={}",d.getId());
            throw new ApiException(HttpStatus.CONFLICT,"The document could not be verified. Download has been blocked.");}
    }
    public record Download(String name,String mediaType,byte[] bytes) { }
}
