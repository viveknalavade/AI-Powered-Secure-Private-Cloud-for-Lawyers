package com.securelawyercloud.ai;
import com.fasterxml.jackson.databind.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import java.net.*;import java.net.http.*;import java.time.Duration;import java.util.*;
@Component @ConditionalOnProperty(name="app.ai.provider",havingValue="gemini")
public class GeminiAnalysisProvider implements AnalysisProvider {
 private final String key,model;private final boolean enabled;private final ObjectMapper json;private final URI endpoint;
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
 @org.springframework.beans.factory.annotation.Autowired
 public GeminiAnalysisProvider(@Value("${app.ai.enabled:false}")boolean enabled,@Value("${app.ai.gemini-key:}")String key,@Value("${app.ai.gemini-model:gemini-3.6-flash}")String model,ObjectMapper json){this(enabled,key,model,json,null);}
 GeminiAnalysisProvider(boolean enabled,String key,String model,ObjectMapper json,URI endpoint){this.enabled=enabled;this.key=key;this.model=model;this.json=json;this.endpoint=endpoint;}
 public boolean configured(){return enabled&&!key.isBlank()&&model.matches("[A-Za-z0-9._-]{1,100}");}
 public String name(){return "Google Gemini";}public String model(){return model;}
 public AnalysisOutput analyze(String source){
  if(!configured())throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Gemini is not configured. Set a private Gemini API key.");
  try{
   var body=Map.of("systemInstruction",Map.of("parts",List.of(Map.of("text",OpenAiAnalysisProvider.INSTRUCTIONS))),"contents",List.of(Map.of("role","user","parts",List.of(Map.of("text",source)))),
    "generationConfig",Map.of("responseMimeType","application/json","responseJsonSchema",AnalysisOutput.schema(),"maxOutputTokens",8192));
   URI uri=endpoint==null?URI.create("https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent"):endpoint;
   var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(45)).header("x-goog-api-key",key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
   var response=http.send(request,info->new LimitedBodySubscriber());
   if(response.statusCode()!=200)throw new ApiException(response.statusCode()==429?HttpStatus.TOO_MANY_REQUESTS:HttpStatus.BAD_GATEWAY,response.statusCode()==429?"Gemini free-tier quota or rate limit reached. Try again after your quota resets.":"Gemini could not complete the request. Check the API key and model access.");
   var root=json.readTree(response.body());var candidates=root.path("candidates");
   if(!candidates.isArray()||candidates.size()!=1||!"STOP".equals(candidates.get(0).path("finishReason").asText()))throw incomplete();
   StringBuilder text=new StringBuilder();for(var part:candidates.get(0).path("content").path("parts")){if(part.path("thought").asBoolean(false))continue;if(!part.path("text").isTextual())throw incomplete();text.append(part.get("text").asText());}
   return AnalysisOutput.parse(json,text.toString());
  }catch(ApiException e){throw e;}catch(InterruptedException e){Thread.currentThread().interrupt();throw unavailable();}catch(Exception e){throw unavailable();}
 }
 private ApiException incomplete(){return new ApiException(HttpStatus.BAD_GATEWAY,"Gemini returned a blocked or incomplete analysis. No new result was saved.");}
 private ApiException unavailable(){return new ApiException(HttpStatus.BAD_GATEWAY,"Gemini analysis could not finish. Check the connection and retry later.");}
}
