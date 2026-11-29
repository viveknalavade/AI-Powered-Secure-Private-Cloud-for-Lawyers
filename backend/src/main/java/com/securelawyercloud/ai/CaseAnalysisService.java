package com.securelawyercloud.ai;
import com.securelawyercloud.document.*;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.beans.factory.annotation.Value;
import java.time.*;import java.util.*;import java.util.concurrent.Semaphore;import java.nio.charset.StandardCharsets;
@Service
public class CaseAnalysisService {
 private final LegalCaseRepository cases;private final CaseDocumentRepository documents;private final CaseSummaryRepository summaries;private final CaseHistoryRepository history;
 private final DocumentService files;private final DocumentCipher cipher;private final CaseTextExtractor extractor;private final AnalysisProvider provider;private final ObjectMapper json;private final TransactionTemplate tx;
 private final Semaphore slots=new Semaphore(2);private final int cooldown;
 public CaseAnalysisService(LegalCaseRepository cases,CaseDocumentRepository documents,CaseSummaryRepository summaries,CaseHistoryRepository history,DocumentService files,DocumentCipher cipher,CaseTextExtractor extractor,AnalysisProvider provider,ObjectMapper json,PlatformTransactionManager manager,@Value("${app.ai.cooldown-seconds:30}")int cooldown){
  this.cases=cases;this.documents=documents;this.summaries=summaries;this.history=history;this.files=files;this.cipher=cipher;this.extractor=extractor;this.provider=provider;this.json=json;tx=new TransactionTemplate(manager);this.cooldown=cooldown;
 }
 public record Source(String id,String name,String coverage){}
 public record Saved(AnalysisOutput insights,List<Source> sources){}
 public record View(String id,String state,boolean configured,boolean canRun,String provider,String model,Instant startedAt,Instant completedAt,boolean stale,Saved result){}
 private record Snapshot(String id,String requestKey,String caseId,String packet,String hash,List<String> documents){}
 private static ApiException missing(){return new ApiException(HttpStatus.NOT_FOUND,"Case not found.");}
 private LegalCase authorized(String user,String id,boolean lawyer){
  var c=cases.findById(id).orElseThrow(CaseAnalysisService::missing);
  if(!c.getLawyer().getUser().getId().equals(user)&&(lawyer||!c.getClient().getUser().getId().equals(user)))throw missing();return c;
 }
 private String fingerprint(LegalCase c){
  String source=c.getTitle()+"\n"+c.getDescription()+"\n"+c.getAdditionalInformation()+"\n"+c.getIncidentDate()+"\n"+c.getLocation()+"\n"+c.getCategory();
  for(var d:documents.findByLegalCaseIdOrderByCreatedAtDescIdDesc(c.getId()))source+="\n"+d.getId()+":"+d.getChecksum();
  return DocumentCipher.checksum(source.getBytes(StandardCharsets.UTF_8));
 }
 public View read(String user,String id){return tx.execute(s->{var c=authorized(user,id,false);return view(c,summaries.findByCaseId(id).orElse(null));});}
 private View view(LegalCase c,CaseSummary a){
  if(a==null)return new View(null,"NOT_RUN",provider.configured(),c.getStatus()!=CaseStatus.REJECTED&&c.getStatus()!=CaseStatus.CLOSED,provider.name(),provider.model(),null,null,false,null);
  Saved saved=null;
  if(a.getEncryptedResult()!=null){byte[] plain=null;try{plain=cipher.decrypt(a.getEncryptedResult(),a.getNonce(),a.aad(),a.getKeyId());saved=json.readValue(plain,Saved.class);}
   catch(Exception e){throw new ApiException(HttpStatus.CONFLICT,"The saved analysis could not be verified. Contact the platform operator.");}finally{if(plain!=null)Arrays.fill(plain,(byte)0);}}
  String state=a.getState();if(state.equals("RUNNING")&&a.getStartedAt().isBefore(Instant.now().minusSeconds(120)))state="INTERRUPTED";
  return new View(a.getId(),state,provider.configured(),c.getStatus()!=CaseStatus.REJECTED&&c.getStatus()!=CaseStatus.CLOSED,provider.name(),a.getModel()==null?provider.model():a.getModel(),a.getStartedAt(),a.getCompletedAt(),saved!=null&&!fingerprint(c).equals(a.getSourceHash()),saved);
 }
 public View analyze(String user,String id,String requestKey,boolean consent){
  // Authorization precedes configuration checks and any decryption or outbound request.
  tx.executeWithoutResult(s->authorized(user,id,true));
  if(!consent)throw new ApiException(HttpStatus.BAD_REQUEST,"Confirm sending this case and extracted document text to the AI provider.");
  if(!provider.configured())throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI analysis is not configured. Ask the platform operator to enable it.");
  if(!slots.tryAcquire())throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Analysis is busy. Please try again shortly.");
  Snapshot snapshot=null;
  try{
   snapshot=tx.execute(s->{var c=cases.lockedAssigned(id,user).orElseThrow(CaseAnalysisService::missing);var a=summaries.findByCaseId(id).orElse(null);
    if(a!=null&&a.getRequestKey().equals(requestKey))return null;
    if(a!=null&&a.getState().equals("RUNNING")&&a.getStartedAt().isAfter(Instant.now().minusSeconds(120)))throw new ApiException(HttpStatus.CONFLICT,"An analysis is already running. Refresh its status shortly.");
    if(a!=null&&a.getStartedAt().isAfter(Instant.now().minusSeconds(cooldown)))throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Please wait before running another analysis.");
    if(c.getStatus()==CaseStatus.REJECTED||c.getStatus()==CaseStatus.CLOSED)throw new ApiException(HttpStatus.CONFLICT,"New analysis is unavailable for rejected or closed cases.");
    if(a==null)a=new CaseSummary(id);a.start(requestKey);summaries.saveAndFlush(a);
    String packet="SOURCE CASE\nTitle: "+c.getTitle()+"\nCategory: "+c.getCategory()+"\nIncident date: "+c.getIncidentDate()+"\nLocation: "+c.getLocation()+"\nDescription: "+c.getDescription()+"\nAdditional information: "+c.getAdditionalInformation();
    return new Snapshot(a.getId(),requestKey,id,packet,fingerprint(c),documents.findByLegalCaseIdOrderByCreatedAtDescIdDesc(id).stream().map(CaseDocument::getId).toList());
   });
   if(snapshot==null)return read(user,id);
   var coverage=new ArrayList<Source>();StringBuilder packet=new StringBuilder(snapshot.packet());int remaining=80000;
   for(String docId:snapshot.documents()){
    if(remaining<=0){coverage.add(new Source(docId,docId,"Skipped: analysis text limit reached."));packet.append("\nSOURCE ").append(docId).append(" SKIPPED: text limit.");continue;}
    // Download checks assignment, AES-GCM and SHA-256 before bytes reach extraction.
    var file=files.download(user,docId);var extracted=extractor.extract(file);String text=extracted.text();String scope=extracted.coverage();
    if(text.length()>remaining){text=text.substring(0,remaining);scope="Partial: case analysis text limit reached.";}
    remaining-=text.length();coverage.add(new Source(docId,file.name(),scope));packet.append("\nSOURCE ").append(docId).append("\nCoverage: ").append(scope).append("\n").append(text);
   }
   AnalysisOutput output=provider.analyze(packet.toString());Snapshot completed=snapshot;
   tx.executeWithoutResult(s->{var c=cases.lockedAssigned(id,user).orElseThrow(CaseAnalysisService::missing);var a=summaries.findByCaseId(id).orElseThrow();
    if(!a.getRequestKey().equals(requestKey)||!a.getState().equals("RUNNING"))throw new ApiException(HttpStatus.CONFLICT,"This run was superseded. Refresh to see the current analysis.");
    byte[] plain=null;try{plain=json.writeValueAsBytes(new Saved(output,coverage));byte[] nonce=cipher.nonce();a.complete(cipher.encrypt(plain,nonce,a.aad()),nonce,cipher.keyId(),completed.hash(),provider.model());summaries.saveAndFlush(a);}
    catch(java.io.IOException e){throw new IllegalStateException("Analysis serialization failed");}finally{if(plain!=null)Arrays.fill(plain,(byte)0);}
    if(fingerprint(c).equals(completed.hash())&&Set.of(CaseStatus.SUBMITTED,CaseStatus.UNDER_REVIEW).contains(c.getStatus())){
     c.recordReviewStatus(CaseStatus.AI_ANALYZED,c.getDecisionNote());cases.flush();history.saveAndFlush(new CaseHistory(id,user,CaseStatus.AI_ANALYZED,"AI-assisted analysis generated; professional review is required."));
    }
   });return read(user,id);
  }catch(RuntimeException e){if(snapshot!=null)tx.executeWithoutResult(s->{cases.lockedAssigned(id,user).orElseThrow(CaseAnalysisService::missing);var a=summaries.findByCaseId(id).orElseThrow();if(a.getRequestKey().equals(requestKey)&&a.getState().equals("RUNNING")){a.fail();summaries.flush();}});throw e;}
  finally{slots.release();}
 }
}
