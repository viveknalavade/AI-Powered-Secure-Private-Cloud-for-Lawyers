package com.securelawyercloud.ai;
import org.junit.jupiter.api.*;import com.fasterxml.jackson.databind.*;import com.sun.net.httpserver.HttpServer;
import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.*;
class GeminiRagProviderTest {
 HttpServer server;GeminiRagProvider provider;ObjectMapper json=new ObjectMapper();AtomicReference<JsonNode> request=new AtomicReference<>();int code=200;String response;
 @BeforeEach void setup()throws Exception{
  var values=new ArrayList<Double>(Collections.nCopies(768,0.0));values.set(0,2.0);response=json.writeValueAsString(Map.of("embeddings",List.of(Map.of("values",values))));
  server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.createContext("/",exchange->{assertThat(exchange.getRequestHeaders().getFirst("x-goog-api-key")).isEqualTo("synthetic-test-key");assertThat(exchange.getRequestURI().getQuery()).isNull();request.set(json.readTree(exchange.getRequestBody()));byte[] bytes=response.getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(code,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();});server.start();provider=new GeminiRagProvider(true,"synthetic-test-key","gemini-3.6-flash","gemini",json,URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/"));
 }
 @AfterEach void stop(){server.stop(0);}
 @Test void embeddingsUseCorrectTaskAndNormalize(){assertThat(provider.embed(List.of("Synthetic"),false).getFirst()[0]).isEqualTo(1);assertThat(request.get().path("requests").get(0).path("taskType").asText()).isEqualTo("RETRIEVAL_DOCUMENT");provider.embed(List.of("Question"),true);assertThat(request.get().path("requests").get(0).path("taskType").asText()).isEqualTo("RETRIEVAL_QUERY");assertThat(request.get().path("requests").get(0).path("outputDimensionality").asInt()).isEqualTo(768);}
 @Test void rejectsInvalidDimensionsCountsAndOversize(){for(String value:List.of("{}","{\"embeddings\":[{\"values\":[1,2]}]}","x".repeat(150001))){response=value;assertThatThrownBy(()->provider.embed(List.of("Synthetic"),false)).hasMessageContaining("unverifiable");}}
 @Test void strictAnswerSchemaAndExactCitations()throws Exception{
  String answer="{\"answer\":\"Due 5 October [DI_001:S1]\",\"insufficientEvidence\":false,\"citations\":[{\"id\":\"DI_001:S1\",\"quote\":\"5 October\"}]}";
  response=json.writeValueAsString(Map.of("candidates",List.of(Map.of("finishReason","STOP","content",Map.of("parts",List.of(Map.of("text",answer)))))));
  var source=new RagContent.Chunk("DI_001:S1","DI_001","synthetic.docx",1,"Due 5 October",null);
  assertThat(provider.answer("When?",List.of(source)).citations()).hasSize(1);assertThat(request.get().path("generationConfig").path("responseJsonSchema").path("required").size()).isEqualTo(3);assertThat(request.get().has("tools")).isFalse();
  response=response.replace("STOP","MAX_TOKENS");assertThatThrownBy(()->provider.answer("When?",List.of(source))).hasMessageContaining("unverifiable");
 }
 @Test void quotaAndConfigurationFailWithoutLeakingUpstream(){response="private upstream detail";code=429;assertThatThrownBy(()->provider.embed(List.of("Synthetic"),false)).hasMessageContaining("quota").hasMessageNotContaining("private");assertThat(new GeminiRagProvider(true,"key","gemini-3.6-flash","openai",json).configured()).isFalse();}
}
