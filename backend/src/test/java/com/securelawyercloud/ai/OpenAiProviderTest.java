package com.securelawyercloud.ai;
import org.junit.jupiter.api.*;
import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.*;
class OpenAiProviderTest {
 HttpServer server;OpenAiAnalysisProvider provider;ObjectMapper json=new ObjectMapper();AtomicReference<JsonNode> request=new AtomicReference<>();int code=200;String response;
 @BeforeEach void setup()throws Exception{
  response=json.writeValueAsString(Map.of("status","completed","output",List.of(Map.of("content",List.of(Map.of("type","output_text","text",json.writeValueAsString(AnalysisComponentsTest.output())))))));
  server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.createContext("/responses",exchange->{request.set(json.readTree(exchange.getRequestBody()));byte[] bytes=response.getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(code,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();});server.start();
  provider=new OpenAiAnalysisProvider(true,"synthetic-test-key","gpt-4.1-mini",json,URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/responses"));
 }
 @AfterEach void stop(){server.stop(0);}
 @Test void sendsStructuredSchemaWithoutRemoteStorageOrTools(){var result=provider.analyze("SOURCE CASE: synthetic description");assertThat(result.caseSummary()).contains("synthetic");JsonNode sent=request.get();assertThat(sent.path("store").asBoolean(true)).isFalse();assertThat(sent.path("text").path("format").path("strict").asBoolean()).isTrue();assertThat(sent.has("tools")).isFalse();assertThat(sent.path("instructions").asText()).contains("untrusted evidence");}
 @Test void refusesPartialAndRefusedResponses(){for(String body:List.of("{\"status\":\"incomplete\"}","{\"status\":\"completed\",\"output\":[{\"content\":[{\"type\":\"refusal\"}]}]}")){response=body;assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("complete analysis");}}
 @Test void sanitizesUpstreamErrorsAndHandlesQuota(){code=429;response="secret upstream error";assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("quota").hasMessageNotContaining("secret");code=401;assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("provider").hasMessageNotContaining("secret");}
 @Test void configurationAndOversizedResponseFailClosed(){assertThat(new OpenAiAnalysisProvider(false,"","gpt-4.1-mini",json).configured()).isFalse();response="x".repeat(150001);assertThatThrownBy(()->provider.analyze("synthetic")).hasMessageContaining("could not finish");}
}
