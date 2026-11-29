package com.securelawyercloud.ai;
import org.junit.jupiter.api.*;import com.fasterxml.jackson.databind.*;import com.sun.net.httpserver.HttpServer;
import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.*;
class GeminiProviderTest {
 HttpServer server;GeminiAnalysisProvider provider;ObjectMapper json=new ObjectMapper();AtomicReference<JsonNode> request=new AtomicReference<>();int code=200;String response;
 @BeforeEach void setup()throws Exception{
  response=json.writeValueAsString(Map.of("candidates",List.of(Map.of("finishReason","STOP","content",Map.of("parts",List.of(Map.of("text",json.writeValueAsString(AnalysisComponentsTest.output()))))))));
  server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.createContext("/generate",exchange->{assertThat(exchange.getRequestHeaders().getFirst("x-goog-api-key")).isEqualTo("synthetic-test-key");assertThat(exchange.getRequestURI().getQuery()).isNull();request.set(json.readTree(exchange.getRequestBody()));byte[] bytes=response.getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(code,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();});server.start();provider=new GeminiAnalysisProvider(true,"synthetic-test-key","gemini-3.6-flash",json,URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/generate"));
 }
 @AfterEach void stop(){server.stop(0);}
 @Test void sendsSchemaAndUsesHeaderForKey(){assertThat(provider.analyze("SOURCE CASE: synthetic").caseSummary()).contains("synthetic");assertThat(request.get().path("generationConfig").path("responseJsonSchema").path("required").size()).isEqualTo(8);assertThat(request.get().has("tools")).isFalse();}
 @Test void refusesTruncationAndBlockedOutputs(){for(String value:List.of("{}","{\"candidates\":[{\"finishReason\":\"MAX_TOKENS\"}]}","{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}")){response=value;assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("incomplete");}}
 @Test void sanitizesQuotaAndAuthFailures(){response="secret upstream detail";code=429;assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("quota").hasMessageNotContaining("secret");code=403;assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("model access").hasMessageNotContaining("secret");}
 @Test void missingKeyAndOversizedBodyFailClosed(){assertThat(new GeminiAnalysisProvider(true,"","gemini-3.6-flash",json).configured()).isFalse();response="x".repeat(150001);assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("could not finish");}
}
