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
class CaseRagIntegrationTest {
 @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry){String url=System.getenv("DB_URL");if(url==null||!url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))throw new IllegalStateException("Use isolated MySQL");}
 @Autowired MockMvc mvc;@Autowired ObjectMapper json;@Autowired UserRepository users;@Autowired ClientRepository clients;@Autowired LawyerRepository lawyers;
 @Autowired LegalCaseRepository cases;@Autowired CaseSummaryRepository summaries;@Autowired CaseRagService service;@Autowired TokenService tokens;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager manager;
 @Autowired DocumentService documents;@Autowired CaseDocumentRepository documentRepo;@Autowired EncryptedDocumentStore store;
 @MockitoBean RagProvider provider;
 Client client;Lawyer lawyer,other;LegalCase c;User admin;String token;TransactionTemplate tx;
 static final String HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
 User user(Role role){return users.saveAndFlush(new User("Synthetic AI "+role,UUID.randomUUID()+"@example.test","9876543210",HASH,role));}
 Lawyer lawyer(){var l=new Lawyer(user(Role.LAWYER),UUID.randomUUID().toString(),"Civil Law",5);l.setVerificationStatus(VerificationStatus.VERIFIED);return lawyers.saveAndFlush(l);}
 @BeforeEach void setup(){tx=new TransactionTemplate(manager);tx.executeWithoutResult(s->{client=clients.saveAndFlush(new Client(user(Role.CLIENT)));lawyer=lawyer();other=lawyer();admin=user(Role.ADMIN);c=cases.saveAndFlush(new LegalCase(client,lawyer,new CaseSubmissionRequest(lawyer.getId(),UUID.randomUUID().toString(),"Synthetic AI review","Civil Law","Synthetic deposit dispute; tenant and owner disagree.",null,"Mumbai",null)));});token=tokens.issue(lawyer.getUser());when(provider.configured()).thenReturn(true);when(provider.embeddingModel()).thenReturn("test-embedding");when(provider.model()).thenReturn("synthetic-test-model");when(provider.embed(anyList(),anyBoolean())).thenAnswer(inv -> ((List<?>)inv.getArgument(0)).stream().map(v -> vector()).toList());when(provider.answer(anyString(),anyList())).thenAnswer(inv -> {List<RagContent.Chunk> src=inv.getArgument(1);return new RagContent.Answer("The synthetic deadline is 5 October.",false,List.of(new RagContent.Citation(src.getFirst().id(),"5 October")));});}
 @AfterEach void cleanup(){tx.executeWithoutResult(s->{for(var d:documentRepo.findByLegalCaseIdOrderByCreatedAtDescIdDesc(c.getId()))try{store.removeRollback(d.getStorageName());}catch(Exception e){throw new RuntimeException(e);}jdbc.update("DELETE FROM case_document_indexes WHERE case_id=?",c.getId());jdbc.update("DELETE FROM documents WHERE case_id=?",c.getId());jdbc.update("DELETE FROM case_summaries WHERE case_id=?",c.getId());jdbc.update("DELETE FROM case_history WHERE case_id=?",c.getId());jdbc.update("DELETE FROM legal_cases WHERE id=?",c.getId());jdbc.update("DELETE FROM clients WHERE id=?",client.getId());jdbc.update("DELETE FROM lawyers WHERE id IN (?,?)",lawyer.getId(),other.getId());jdbc.update("DELETE FROM users WHERE id IN (?,?,?,?)",client.getUser().getId(),lawyer.getUser().getId(),other.getUser().getId(),admin.getId());});}
 static double[] vector(){double[] v=new double[768];v[0]=1;return v;}
 String path(){return "/api/cases/"+c.getId()+"/rag";}
 String key(){return UUID.randomUUID().toString();}
 CaseRagService.View index(){return service.index(lawyer.getUser().getId(),c.getId(),key(),true);}
 CaseRagService.Response ask(){return service.ask(lawyer.getUser().getId(),c.getId(),"What is the deadline?",key(),true);}
 void upload()throws Exception{try(var doc=new org.apache.poi.xwpf.usermodel.XWPFDocument();var bytes=new java.io.ByteArrayOutputStream()){doc.createParagraph().createRun().setText("Synthetic evidence only. The deposit must be returned by 5 October. No real parties are involved.");doc.write(bytes);documents.upload(client.getUser().getId(),c.getId(),List.of(new org.springframework.mock.web.MockMultipartFile("files","synthetic.docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document",bytes.toByteArray())));}}
 @Test void accessIsAssignedLawyerOnly()throws Exception{
  mvc.perform(get(path())).andExpect(status().isUnauthorized());
  for(User denied:List.of(client.getUser(),admin)){
   mvc.perform(get(path()).header("Authorization","Bearer "+tokens.issue(denied))).andExpect(status().isForbidden());
   mvc.perform(post(path()+"/ask").header("Authorization","Bearer "+tokens.issue(denied)).contentType("application/json").content(json.writeValueAsString(Map.of("requestKey",key(),"consent",true,"question","Test")))).andExpect(status().isForbidden());
  }
  mvc.perform(get(path()).header("Authorization","Bearer "+tokens.issue(other.getUser()))).andExpect(status().isNotFound());
  assertThatThrownBy(()->service.index(other.getUser().getId(),c.getId(),key(),true)).isInstanceOf(ApiException.class);
  assertThatThrownBy(()->service.ask(other.getUser().getId(),c.getId(),"Test",key(),true)).isInstanceOf(ApiException.class);
  verify(provider,never()).embed(anyList(),anyBoolean());
 }
 @Test void encryptedIndexRetrievesCitationsWithoutChangingCaseStatus()throws Exception{
  upload();assertThat(index().state()).isEqualTo("READY");var answer=ask();assertThat(answer.sources()).hasSize(1);assertThat(answer.sources().getFirst().quote()).isEqualTo("5 October");
  assertThat(cases.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.SUBMITTED);
  byte[] saved=jdbc.queryForObject("SELECT encrypted_index FROM case_document_indexes WHERE case_id=?",byte[].class,c.getId());assertThat(new String(saved,java.nio.charset.StandardCharsets.UTF_8)).doesNotContain("Synthetic evidence","5 October");
  mvc.perform(get(path()).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store"))).andExpect(jsonPath("segments").value(1));
 }
 @Test void noReadableDocumentsAbstainsWithoutProviderCall(){assertThat(index().state()).isEqualTo("EMPTY");assertThatThrownBy(this::ask).isInstanceOf(ApiException.class);verify(provider,never()).embed(anyList(),anyBoolean());verify(provider,never()).answer(anyString(),anyList());}
 @Test void staleEvidenceBlocksOutboundQuestion()throws Exception{upload();index();upload();assertThat(service.read(lawyer.getUser().getId(),c.getId()).stale()).isTrue();assertThatThrownBy(this::ask).isInstanceOf(ApiException.class);verify(provider,never()).embed(anyList(),eq(true));}
 @Test void sameIndexRequestDeduplicatesAndConsentIsRequired()throws Exception{upload();String key=key();service.index(lawyer.getUser().getId(),c.getId(),key,true);service.index(lawyer.getUser().getId(),c.getId(),key,true);verify(provider,times(1)).embed(anyList(),eq(false));assertThatThrownBy(()->service.ask(lawyer.getUser().getId(),c.getId(),"Test",key(),false)).isInstanceOf(ApiException.class);mvc.perform(post(path()+"/ask").header("Authorization","Bearer "+token).contentType("application/json").content("{\"question\":\"\",\"requestKey\":\"wrong\",\"consent\":true}")).andExpect(status().isBadRequest());}
 @Test void tamperedIndexIsNotUsed()throws Exception{upload();index();jdbc.update("UPDATE case_document_indexes SET encrypted_index=? WHERE case_id=?",new byte[]{1,2,3},c.getId());assertThatThrownBy(this::ask).isInstanceOf(ApiException.class).hasMessageContaining("verified");verify(provider,never()).embed(anyList(),eq(true));}
 @Test void unknownCitationsAreRejectedAndFailedQuestionsReleaseLease()throws Exception{upload();index();doReturn(new RagContent.Answer("Invented",false,List.of(new RagContent.Citation("DI_999:S1","5 October")))).when(provider).answer(anyString(),anyList());assertThatThrownBy(this::ask).isInstanceOf(ApiException.class).hasMessageContaining("verified");assertThat(jdbc.queryForObject("SELECT question_started_at FROM case_document_indexes WHERE case_id=?",java.sql.Timestamp.class,c.getId())).isNull();}
 @Test void concurrentIndexAndLateNewEvidenceCannotPublishOldIndex()throws Exception{
  upload();var entered=new CountDownLatch(1);var release=new CountDownLatch(1);when(provider.embed(anyList(),eq(false))).thenAnswer(inv->{entered.countDown();if(!release.await(10,TimeUnit.SECONDS))throw new RuntimeException();return List.of(vector());});
  try(var pool=Executors.newSingleThreadExecutor()){var future=pool.submit(this::index);assertThat(entered.await(10,TimeUnit.SECONDS)).isTrue();try{assertThatThrownBy(this::index).isInstanceOf(ApiException.class).hasMessageContaining("already running");upload();}finally{release.countDown();}assertThatThrownBy(()->future.get(10,TimeUnit.SECONDS)).hasCauseInstanceOf(ApiException.class);assertThat(service.read(lawyer.getUser().getId(),c.getId()).state()).isEqualTo("FAILED");}
 }
 @Test void newEvidenceDuringAnswerSuppressesResult()throws Exception{upload();index();doAnswer(inv->{upload();List<RagContent.Chunk> src=inv.getArgument(1);return new RagContent.Answer("5 October",false,List.of(new RagContent.Citation(src.getFirst().id(),"5 October")));}).when(provider).answer(anyString(),anyList());assertThatThrownBy(this::ask).isInstanceOf(ApiException.class);}
}
