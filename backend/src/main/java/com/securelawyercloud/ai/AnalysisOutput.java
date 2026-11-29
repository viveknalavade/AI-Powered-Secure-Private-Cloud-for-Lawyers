package com.securelawyercloud.ai;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.http.HttpStatus;
/** Closed output contract. All provider output is untrusted until validated here. */
public record AnalysisOutput(String caseSummary,List<String> importantDates,List<String> peopleParties,List<String> keyFacts,
 List<String> legalConcerns,List<String> keyIssues,Priority riskPriority,List<String> recommendedNextSteps){
 public record Priority(String level,String rationale){}
 public static final List<String> FIELDS=List.of("caseSummary","importantDates","peopleParties","keyFacts","legalConcerns","keyIssues","riskPriority","recommendedNextSteps");
 public static AnalysisOutput parse(ObjectMapper mapper,String content){
  try {
   if(content.length()>60000)throw new IllegalArgumentException();
   JsonNode n=mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(content);if(!n.isObject()||n.size()!=8||!n.hasNonNull("riskPriority"))throw new IllegalArgumentException();
   text(n.get("caseSummary"),6000);
   for(String field:FIELDS)if(!field.equals("caseSummary")&&!field.equals("riskPriority")){
    JsonNode a=n.get(field);if(a==null||!a.isArray()||a.size()>30)throw new IllegalArgumentException();for(JsonNode item:a)text(item,1800);
   }
   JsonNode r=n.get("riskPriority");if(!r.isObject()||r.size()!=2||!Set.of("LOW","MEDIUM","HIGH","CRITICAL").contains(r.path("level").asText()))throw new IllegalArgumentException();text(r.get("rationale"),1800);
   return mapper.treeToValue(n,AnalysisOutput.class);
  }catch(Exception e){throw new ApiException(HttpStatus.BAD_GATEWAY,"The AI returned an incomplete or invalid analysis. No new result was saved. Please retry.");}
 }
 private static void text(JsonNode n,int max){if(n==null||!n.isTextual()||n.asText().isBlank()||n.asText().length()>max)throw new IllegalArgumentException();}
 public static Map<String,Object> schema(){
  Map<String,Object> text=Map.of("type","string");Map<String,Object> fields=new LinkedHashMap<>();
  for(String f:FIELDS)fields.put(f,f.equals("caseSummary")?text:Map.of("type","array","items",text));
  fields.put("riskPriority",Map.of("type","object","properties",Map.of("level",Map.of("type","string","enum",List.of("LOW","MEDIUM","HIGH","CRITICAL")),"rationale",text),"required",List.of("level","rationale"),"additionalProperties",false));
  return Map.of("type","object","properties",fields,"required",FIELDS,"additionalProperties",false);
 }
}
