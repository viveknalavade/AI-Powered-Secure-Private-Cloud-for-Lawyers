package com.securelawyercloud.ai;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.entity.*;import com.securelawyercloud.repository.*;import com.securelawyercloud.dto.CaseSubmissionRequest;
import com.securelawyercloud.security.TokenService;import com.securelawyercloud.document.*;import com.securelawyercloud.exception.ApiException;
import org.junit.jupiter.api.*;import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;import org.springframework.test.context.DynamicPropertyRegistry;import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.http.HttpStatus;
import java.util.*;import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties="app.ai.cooldown-seconds=0") @AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS",matches="true")
class CaseAnalysisIntegrationTest {
 @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry){String url=System.getenv("DB_URL");if(url==null||!url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))throw new IllegalStateException("Use isolated MySQL");}
 @Autowired MockMvc mvc;@Autowired ObjectMapper json;@Autowired UserRepository users;@Autowired ClientRepository clients;@Autowired LawyerRepository lawyers;
 @Autowired LegalCaseRepository cases;@Autowired CaseSummaryRepository summaries;@Autowired CaseAnalysisService service;@Autowired TokenService tokens;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager manager;
 @Autowired DocumentService documents;@Autowired CaseDocumentRepository documentRepo;@Autowired EncryptedDocumentStore store;
 @MockitoBean AnalysisProvider provider;
 Client client;Lawyer lawyer,other;LegalCase c;User admin;String token;TransactionTemplate tx;
 static final String HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
 User user(Role role){return users.saveAndFlush(new User("Synthetic AI "+role,UUID.randomUUID()+"@example.test","9876543210",HASH,role));}
 Lawyer lawyer(){var l=new Lawyer(user(Role.LAWYER),UUID.randomUUID().toString(),"Civil Law",5);l.setVerificationStatus(VerificationStatus.VERIFIED);return lawyers.saveAndFlush(l);}
 @BeforeEach void setup(){tx=new TransactionTemplate(manager);tx.executeWithoutResult(s->{client=clients.saveAndFlush(new Client(user(Role.CLIENT)));lawyer=lawyer();other=lawyer();admin=user(Role.ADMIN);c=cases.saveAndFlush(new LegalCase(client,lawyer,new CaseSubmissionRequest(lawyer.getId(),UUID.randomUUID().toString(),"Synthetic AI review","Civil Law","Synthetic deposit dispute; tenant and owner disagree.",null,"Mumbai",null)));});token=tokens.issue(lawyer.getUser());when(provider.configured()).thenReturn(true);when(provider.name()).thenReturn("Test provider");when(provider.model()).thenReturn("synthetic-test-model");when(provider.analyze(anyString())).thenReturn(AnalysisComponentsTest.output());}
 @AfterEach void cleanup(){tx.executeWithoutResult(s->{for(var d:documentRepo.findByLegalCaseIdOrderByCreatedAtDescIdDesc(c.getId()))try{store.removeRollback(d.getStorageName());}catch(Exception e){throw new RuntimeException(e);}jdbc.update("DELETE FROM documents WHERE case_id=?",c.getId());jdbc.update("DELETE FROM case_summaries WHERE case_id=?",c.getId());jdbc.update("DELETE FROM case_history WHERE case_id=?",c.getId());jdbc.update("DELETE FROM legal_cases WHERE id=?",c.getId());jdbc.update("DELETE FROM clients WHERE id=?",client.getId());jdbc.update("DELETE FROM lawyers WHERE id IN (?,?)",lawyer.getId(),other.getId());jdbc.update("DELETE FROM users WHERE id IN (?,?,?,?)",client.getUser().getId(),lawyer.getUser().getId(),other.getUser().getId(),admin.getId());});}
 String path(){return "/api/cases/"+c.getId()+"/ai";}
 String body(String key)throws Exception{return json.writeValueAsString(Map.of("requestKey",key,"consent",true));}
 String key(){return UUID.randomUUID().toString();}
 CaseAnalysisService.View run(){return service.analyze(lawyer.getUser().getId(),c.getId(),key(),true);}
 @Test void participantPermissionsPrecedeProviderOrDecryption()throws Exception{
  mvc.perform(get(path()).header("Authorization","Bearer "+tokens.issue(client.getUser()))).andExpect(status().isOk()).andExpect(jsonPath("state").value("NOT_RUN"));
  mvc.perform(get(path()).header("Authorization","Bearer "+tokens.issue(other.getUser()))).andExpect(status().isNotFound());
  mvc.perform(get(path()).header("Authorization","Bearer "+tokens.issue(admin))).andExpect(status().isForbidden());
  mvc.perform(get(path())).andExpect(status().isUnauthorized());
  for(String denied:List.of(tokens.issue(client.getUser()),tokens.issue(admin)))mvc.perform(post(path()+"/analyze").header("Authorization","Bearer "+denied).contentType("application/json").content(body(key()))).andExpect(status().isForbidden());
  mvc.perform(post(path()+"/analyze").header("Authorization","Bearer "+tokens.issue(other.getUser())).contentType("application/json").content(body(key()))).andExpect(status().isNotFound());verify(provider,never()).analyze(anyString());
 }
 @Test void storesEncryptedResultAndUpdatesClientStatusAndHistory()throws Exception{
  mvc.perform(post(path()+"/analyze").header("Authorization","Bearer "+token).contentType("application/json").content(body(key()))).andExpect(status().isOk()).andExpect(jsonPath("id").value(org.hamcrest.Matchers.startsWith("CSI_"))).andExpect(jsonPath("result.insights.riskPriority.level").value("MEDIUM"));
  assertThat(cases.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.AI_ANALYZED);
  var stored=summaries.findByCaseId(c.getId()).orElseThrow();assertThat(new String(stored.getEncryptedResult(),java.nio.charset.StandardCharsets.UTF_8)).doesNotContain("synthetic deposit");
  mvc.perform(get(path()).header("Authorization","Bearer "+tokens.issue(client.getUser()))).andExpect(status().isOk()).andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store"))).andExpect(jsonPath("result.insights.caseSummary").value("CASE: synthetic deposit dispute."));
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM case_history WHERE case_id=? AND status='AI_ANALYZED'",Long.class,c.getId())).isEqualTo(1);
 }
 @Test void sameRequestDoesNotChargeAgainAndFailedRerunPreservesResult(){String key=key();service.analyze(lawyer.getUser().getId(),c.getId(),key,true);service.analyze(lawyer.getUser().getId(),c.getId(),key,true);verify(provider,times(1)).analyze(anyString());when(provider.analyze(anyString())).thenThrow(new ApiException(HttpStatus.BAD_GATEWAY,"Synthetic upstream failure"));assertThatThrownBy(this::run).isInstanceOf(ApiException.class);var view=service.read(client.getUser().getId(),c.getId());assertThat(view.state()).isEqualTo("FAILED");assertThat(view.result().insights().caseSummary()).contains("synthetic");}
 @Test void rejectsMissingConsentConfigurationAndMalformedInput()throws Exception{
  mvc.perform(post(path()+"/analyze").header("Authorization","Bearer "+token).contentType("application/json").content("{\"requestKey\":\"wrong\",\"consent\":true}")).andExpect(status().isBadRequest());
  assertThatThrownBy(()->service.analyze(lawyer.getUser().getId(),c.getId(),key(),false)).isInstanceOf(ApiException.class);
  when(provider.configured()).thenReturn(false);mvc.perform(post(path()+"/analyze").header("Authorization","Bearer "+token).contentType("application/json").content(body(key()))).andExpect(status().isServiceUnavailable());assertThat(summaries.findByCaseId(c.getId())).isEmpty();verify(provider,never()).analyze(anyString());
 }
 @Test void newEvidenceMarksResultStaleAndImagesAreExplicitlySkipped()throws Exception{
  run();byte[] image=java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a3ioAAAAASUVORK5CYII=");
  documents.upload(client.getUser().getId(),c.getId(),List.of(new org.springframework.mock.web.MockMultipartFile("files","synthetic.png","image/png",image)));
  assertThat(service.read(client.getUser().getId(),c.getId()).stale()).isTrue();var view=run();assertThat(view.stale()).isFalse();assertThat(view.result().sources()).hasSize(1);assertThat(view.result().sources().getFirst().coverage()).contains("OCR");
 }
 @Test void tamperedEncryptedAnalysisIsBlocked(){run();jdbc.update("UPDATE case_summaries SET encrypted_result=? WHERE case_id=?",new byte[]{1,2,3},c.getId());assertThatThrownBy(()->service.read(client.getUser().getId(),c.getId())).isInstanceOf(ApiException.class).hasMessageContaining("verified");}
 @Test void concurrentRunIsRejectedAndLateOutputCannotUndoAcceptance()throws Exception{
  var entered=new CountDownLatch(1);var release=new CountDownLatch(1);when(provider.analyze(anyString())).thenAnswer(inv->{entered.countDown();if(!release.await(10,TimeUnit.SECONDS))throw new RuntimeException();return AnalysisComponentsTest.output();});
  try(var pool=Executors.newSingleThreadExecutor()){var future=pool.submit(this::run);assertThat(entered.await(10,TimeUnit.SECONDS)).isTrue();try{assertThatThrownBy(this::run).isInstanceOf(ApiException.class).hasMessageContaining("already running");tx.executeWithoutResult(s->{var current=cases.lockedAssigned(c.getId(),lawyer.getUser().getId()).orElseThrow();current.recordReviewStatus(CaseStatus.ACCEPTED,"Synthetic accepted");cases.flush();});}finally{release.countDown();}assertThat(future.get(10,TimeUnit.SECONDS).state()).isEqualTo("COMPLETE");assertThat(cases.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.ACCEPTED);}
 }
 @Test void rejectedCasesCannotTriggerNewAnalysis(){tx.executeWithoutResult(s->{var current=cases.findById(c.getId()).orElseThrow();current.recordReviewStatus(CaseStatus.REJECTED,"Synthetic rejected");cases.flush();});assertThatThrownBy(this::run).isInstanceOf(ApiException.class);verify(provider,never()).analyze(anyString());}
}
