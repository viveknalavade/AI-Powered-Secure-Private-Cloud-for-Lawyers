package com.securelawyercloud.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.document.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;import java.sql.Timestamp;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.Semaphore;

@Service
public class CaseRagService {
 private final LegalCaseRepository cases;private final CaseDocumentRepository documents;private final DocumentService files;private final DocumentCipher cipher;private final CaseTextExtractor extractor;private final RagProvider provider;private final ObjectMapper json;private final JdbcTemplate db;private final TransactionTemplate tx;
 private final Semaphore slots=new Semaphore(2);
 public CaseRagService(LegalCaseRepository cases,CaseDocumentRepository documents,DocumentService files,DocumentCipher cipher,CaseTextExtractor extractor,RagProvider provider,ObjectMapper json,JdbcTemplate db,PlatformTransactionManager manager){this.cases=cases;this.documents=documents;this.files=files;this.cipher=cipher;this.extractor=extractor;this.provider=provider;this.json=json;this.db=db;tx=new TransactionTemplate(manager);}
 public record View(String state,boolean configured,boolean stale,int segments,List<RagContent.Coverage> sources,Instant completedAt){}
 public record Source(String id,String documentId,String name,int segment,String quote){}
 public record Response(String answer,boolean insufficientEvidence,List<Source> sources,String model){}
 private record Row(String state,String request,Instant started,Instant completed,String hash,String model,byte[] encrypted,byte[] nonce,String key,Instant questionStarted,String questionKey){}
 private record Snapshot(String hash,List<String> documents){}
 private static ApiException missing(){return new ApiException(HttpStatus.NOT_FOUND,"Case not found.");}
 private static ApiException conflict(String message){return new ApiException(HttpStatus.CONFLICT,message);}
 private LegalCase authorized(String user,String id){return cases.lockedAssigned(id,user).orElseThrow(CaseRagService::missing);}
 private String fingerprint(String id){var text=new StringBuilder("SLC-RAG-CHUNK-v1");for(var d:documents.findByLegalCaseIdOrderByCreatedAtDescIdDesc(id))text.append('\n').append(d.getId()).append(':').append(d.getChecksum());return DocumentCipher.checksum(text.toString().getBytes(StandardCharsets.UTF_8));}
 private Row row(String id){return db.query("SELECT * FROM case_document_indexes WHERE case_id=?",(r,n)->new Row(r.getString("state"),r.getString("request_key"),r.getTimestamp("started_at").toInstant(),instant(r.getTimestamp("completed_at")),r.getString("source_hash"),r.getString("embedding_model"),r.getBytes("encrypted_index"),r.getBytes("nonce"),r.getString("key_id"),instant(r.getTimestamp("question_started_at")),r.getString("question_key")),id).stream().findFirst().orElse(null);}
 private static Instant instant(Timestamp t){return t==null?null:t.toInstant();}
 private byte[] aad(String id,String hash,String model){return ("SLC-RAG-v1\n"+id+"\n"+hash+"\n"+model).getBytes(StandardCharsets.UTF_8);}
 private RagContent.Index decrypt(String id,Row row){
  if(row.encrypted()==null)return new RagContent.Index(List.of(),List.of());byte[] plain=null;
  try{if(row.encrypted().length>1500000)throw new IllegalArgumentException();plain=cipher.decrypt(row.encrypted(),row.nonce(),aad(id,row.hash(),row.model()),row.key());var index=json.readValue(plain,RagContent.Index.class);if(index.chunks().size()>RagContent.MAX_CHUNKS)throw new IllegalArgumentException();return index;}
  catch(Exception e){throw conflict("The document index could not be verified. Rebuild it or contact the operator.");}finally{if(plain!=null)Arrays.fill(plain,(byte)0);}
 }
 private boolean stale(String id,Row row){return row.encrypted()!=null&&(!fingerprint(id).equals(row.hash())||!provider.embeddingModel().equals(row.model()));}
 private boolean running(Row row){return row!=null&&row.state().equals("RUNNING")&&row.started().isAfter(Instant.now().minusSeconds(180));}
 private boolean asking(Row row){return row!=null&&row.questionStarted()!=null&&row.questionStarted().isAfter(Instant.now().minusSeconds(90));}
 public View read(String user,String id){return tx.execute(s->{authorized(user,id);var r=row(id);if(r==null)return new View("NOT_READY",provider.configured(),false,0,List.of(),null);var index=decrypt(id,r);return new View(r.state().equals("RUNNING")&&!running(r)?"INTERRUPTED":r.state(),provider.configured(),stale(id,r),index.chunks().size(),index.sources(),r.completed());});}
 private void consent(String user,String id,boolean consent){tx.executeWithoutResult(s->authorized(user,id));if(!consent)throw new ApiException(HttpStatus.BAD_REQUEST,"Confirm sending extracted text and questions to Gemini.");if(!provider.configured())throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Document Q&A requires a privately configured Gemini provider.");}
 private void acquire(){if(!slots.tryAcquire())throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Document Q&A is busy. Please try again shortly.");}
 public View index(String user,String id,String key,boolean consent){
  consent(user,id,consent);acquire();boolean claimed=false;
  try{
   Snapshot snapshot=tx.execute(s->{authorized(user,id);var r=row(id);if(r!=null&&key.equals(r.request()))return null;
    if(running(r)||asking(r))throw conflict("Document Q&A is already running. Refresh its status shortly.");
    if(r!=null&&r.started().isAfter(Instant.now().minusSeconds(15)))throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Please wait 15 seconds before rebuilding.");
    if(r==null)db.update("INSERT INTO case_document_indexes(case_id,state,request_key,started_at) VALUES(?,'RUNNING',?,?)",id,key,Timestamp.from(Instant.now()));
    else db.update("UPDATE case_document_indexes SET state='RUNNING',request_key=?,started_at=? WHERE case_id=?",key,Timestamp.from(Instant.now()),id);
    return new Snapshot(fingerprint(id),documents.findByLegalCaseIdOrderByCreatedAtDescIdDesc(id).stream().map(CaseDocument::getId).toList());
   });
   if(snapshot==null)return read(user,id);claimed=true;
   var chunks=new ArrayList<RagContent.Chunk>();var coverage=new ArrayList<RagContent.Coverage>();
   for(String doc:snapshot.documents()){
    if(chunks.size()>=RagContent.MAX_CHUNKS){coverage.add(new RagContent.Coverage(doc,doc,"Skipped: 40-segment case limit reached."));continue;}
    var file=files.download(user,doc);var extracted=extractor.extract(file);
    var parts=RagContent.split(doc,file.name(),extracted.text(),RagContent.MAX_CHUNKS-chunks.size());
    boolean partial=!parts.isEmpty()&&!extracted.text().endsWith(parts.getLast().text());
    coverage.add(new RagContent.Coverage(doc,file.name(),partial?"Partial: 40-segment case limit reached.":extracted.coverage()));chunks.addAll(parts);
   }
   var embedded=new ArrayList<RagContent.Chunk>();
   for(int start=0;start<chunks.size();start+=8){
    // Recheck assignment and evidence before every outbound batch.
    tx.executeWithoutResult(s->{authorized(user,id);if(!fingerprint(id).equals(snapshot.hash()))throw conflict("Evidence changed. Rebuild the index.");});
    var batch=chunks.subList(start,Math.min(start+8,chunks.size()));var vectors=provider.embed(batch.stream().map(RagContent.Chunk::text).toList(),false);
    if(vectors.size()!=batch.size())throw conflict("Incomplete document embeddings. Rebuild the index.");
    for(int i=0;i<batch.size();i++){var c=batch.get(i);embedded.add(new RagContent.Chunk(c.id(),c.documentId(),c.name(),c.segment(),c.text(),RagContent.normalize(vectors.get(i))));}
   }
   tx.executeWithoutResult(s->{authorized(user,id);var r=row(id);if(!r.request().equals(key)||!r.state().equals("RUNNING"))throw conflict("This indexing run was superseded.");if(!fingerprint(id).equals(snapshot.hash()))throw conflict("Evidence changed while indexing. Rebuild the index.");
    byte[] plain=null;try{plain=json.writeValueAsBytes(new RagContent.Index(embedded,coverage));byte[] nonce=cipher.nonce();db.update("UPDATE case_document_indexes SET state=?,completed_at=?,source_hash=?,embedding_model=?,encrypted_index=?,nonce=?,key_id=? WHERE case_id=?",embedded.isEmpty()?"EMPTY":"READY",Timestamp.from(Instant.now()),snapshot.hash(),provider.embeddingModel(),cipher.encrypt(plain,nonce,aad(id,snapshot.hash(),provider.embeddingModel())),nonce,cipher.keyId(),id);}catch(java.io.IOException e){throw new IllegalStateException("Index serialization failed");}finally{if(plain!=null)Arrays.fill(plain,(byte)0);}
   });return read(user,id);
  }catch(RuntimeException e){if(claimed)tx.executeWithoutResult(s->db.update("UPDATE case_document_indexes SET state='FAILED' WHERE case_id=? AND request_key=? AND state='RUNNING'",id,key));throw e;}finally{slots.release();}
 }
 public Response ask(String user,String id,String question,String key,boolean consent){
  consent(user,id,consent);if(question==null||question.isBlank()||question.length()>1000)throw new ApiException(HttpStatus.BAD_REQUEST,"Enter a question up to 1,000 characters.");acquire();boolean claimed=false;
  try{
   Row snapshot=tx.execute(s->{authorized(user,id);var r=row(id);ready(id,r);if(asking(r))throw conflict("A question is already running. Please wait.");if(key.equals(r.questionKey()))throw conflict("This question request was already submitted. Submit a new question if needed.");db.update("UPDATE case_document_indexes SET question_started_at=?,question_key=? WHERE case_id=?",Timestamp.from(Instant.now()),key,id);return r;});claimed=true;
   var index=decrypt(id,snapshot);var query=provider.embed(List.of(question),true);var sources=RagContent.retrieve(index.chunks(),query.getFirst());
   // Verify original ciphertext again before using saved extracted evidence.
   for(String doc:sources.stream().map(RagContent.Chunk::documentId).distinct().toList()){var file=files.download(user,doc);Arrays.fill(file.bytes(),(byte)0);}
   tx.executeWithoutResult(s->{authorized(user,id);ready(id,row(id));if(!fingerprint(id).equals(snapshot.hash()))throw conflict("Evidence changed. Rebuild the index.");});
   var answer=provider.answer(question,sources);
   // Validate even adapter output at the trust boundary, including exact source quotes.
   RagContent.Answer validated;try{validated=RagContent.parse(json,json.writeValueAsString(answer),sources);}catch(Exception e){throw new ApiException(HttpStatus.BAD_GATEWAY,"The answer's sources could not be verified. Please try another question.");}
   tx.executeWithoutResult(s->{authorized(user,id);var r=row(id);ready(id,r);if(!key.equals(r.questionKey())||!snapshot.hash().equals(r.hash()))throw conflict("The documents changed during this question. Rebuild and ask again.");});
   return new Response(validated.answer(),validated.insufficientEvidence(),validated.citations().stream().map(c->{var src=sources.stream().filter(v->v.id().equals(c.id())).findFirst().orElseThrow();return new Source(src.id(),src.documentId(),src.name(),src.segment(),c.quote());}).toList(),provider.model());
  }finally{try{if(claimed)tx.executeWithoutResult(s->db.update("UPDATE case_document_indexes SET question_started_at=NULL WHERE case_id=? AND question_key=?",id,key));}finally{slots.release();}}
 }
 private void ready(String id,Row r){if(r==null||!r.state().equals("READY")||stale(id,r))throw conflict("Prepare a current document index before asking a question.");}
}
