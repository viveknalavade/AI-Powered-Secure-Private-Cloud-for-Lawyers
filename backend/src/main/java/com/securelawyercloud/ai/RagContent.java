package com.securelawyercloud.ai;

import com.fasterxml.jackson.databind.*;
import java.util.*;

/** Bounded chunks and validated citations. Segment numbers refer to extracted text, not PDF pages. */
public final class RagContent {
 private RagContent(){}
 public static final int DIMENSIONS=768, MAX_CHUNKS=40;
 public record Chunk(String id,String documentId,String name,int segment,String text,double[] vector){}
 public record Coverage(String documentId,String name,String coverage){}
 public record Index(List<Chunk> chunks,List<Coverage> sources){}
 public record Citation(String id,String quote){}
 public record Answer(String answer,boolean insufficientEvidence,List<Citation> citations){}
 public static List<Chunk> split(String documentId,String name,String text,int remaining){
  var result=new ArrayList<Chunk>();
  for(int start=0;start<text.length()&&result.size()<remaining;){
   int end=Math.min(start+1200,text.length());
   // Never split a UTF-16 surrogate pair.
   if(end<text.length()&&Character.isHighSurrogate(text.charAt(end-1)))end--;
   int segment=result.size()+1;String part=text.substring(start,end);
   if(!part.isBlank())result.add(new Chunk(documentId+":S"+segment,documentId,name,segment,part,null));
   if(end==text.length())break;start=end-150;
   if(Character.isLowSurrogate(text.charAt(start)))start++;
  }
  return result;
 }
 public static double[] normalize(double[] vector){
  if(vector==null||vector.length!=DIMENSIONS)throw new IllegalArgumentException("Invalid embedding dimensions");
  double norm=0;for(double v:vector){if(!Double.isFinite(v)||Math.abs(v)>1e6)throw new IllegalArgumentException("Invalid embedding");norm+=v*v;}
  if(norm<1e-20)throw new IllegalArgumentException("Empty embedding");
  norm=Math.sqrt(norm);double[] result=vector.clone();for(int i=0;i<result.length;i++)result[i]/=norm;return result;
 }
 public static List<Chunk> retrieve(List<Chunk> chunks,double[] query){
  double[] normalized=normalize(query);
  return chunks.stream().sorted(Comparator.<Chunk>comparingDouble(c->score(normalize(c.vector()),normalized)).reversed().thenComparing(Chunk::id)).limit(5).toList();
 }
 private static double score(double[] a,double[] b){double score=0;for(int i=0;i<a.length;i++)score+=a[i]*b[i];return score;}
 public static Answer parse(ObjectMapper json,String text,List<Chunk> sources)throws Exception{
  if(text.length()>16000)throw new IllegalArgumentException();
  var root=json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(text);
  if(!root.isObject()||root.size()!=3||!root.path("answer").isTextual()||!root.path("insufficientEvidence").isBoolean()||!root.path("citations").isArray())throw new IllegalArgumentException();
  String answer=root.get("answer").asText();if(answer.isBlank()||answer.length()>6000)throw new IllegalArgumentException();
  var citations=new ArrayList<Citation>();var seen=new HashSet<String>();
  for(var node:root.get("citations")){
   if(!node.isObject()||node.size()!=2||!node.path("id").isTextual()||!node.path("quote").isTextual())throw new IllegalArgumentException();
   String id=node.get("id").asText(),quote=node.get("quote").asText();
   var chunk=sources.stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(IllegalArgumentException::new);
   if(!seen.add(id)||quote.isBlank()||quote.length()>500||!chunk.text().contains(quote))throw new IllegalArgumentException("Unverifiable citation");
   citations.add(new Citation(id,quote));
  }
  boolean insufficient=root.get("insufficientEvidence").asBoolean();
  if(citations.size()>5||(!insufficient&&citations.isEmpty()))throw new IllegalArgumentException("Missing citations");
  // An abstention is server-owned, so an uncited model answer cannot masquerade as evidence.
  return new Answer(insufficient?"The retrieved excerpts do not contain enough information to answer this question. Review the original documents or add more evidence.":answer,insufficient,List.copyOf(citations));
 }
 public static Map<String,Object> schema(){
  return Map.of("type","object","additionalProperties",false,"required",List.of("answer","insufficientEvidence","citations"),"properties",Map.of(
   "answer",Map.of("type","string"),"insufficientEvidence",Map.of("type","boolean"),"citations",Map.of("type","array","items",Map.of("type","object","additionalProperties",false,"required",List.of("id","quote"),"properties",Map.of("id",Map.of("type","string"),"quote",Map.of("type","string"))))));
 }
}
