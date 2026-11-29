package com.securelawyercloud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS",matches="true")
class CaseSubmissionIntegrationTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL");
        if(url==null || !url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))
            throw new IllegalStateException("Case tests require an isolated database");
        registry.add("spring.datasource.url",()->url);
    }
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users;
    @Autowired ClientRepository clients; @Autowired LawyerRepository lawyers; @Autowired AdminRepository admins;
    @Autowired LegalCaseRepository cases; @Autowired TokenService tokens;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    private static final String HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    Client client,other; Lawyer lawyer; String token;
    User user(Role role){return users.saveAndFlush(new User("Synthetic "+role,UUID.randomUUID()+"@example.test","9876543210",HASH,role));}
    @BeforeEach void setup(){
        client=clients.saveAndFlush(new Client(user(Role.CLIENT)));other=clients.saveAndFlush(new Client(user(Role.CLIENT)));
        lawyer=new Lawyer(user(Role.LAWYER),UUID.randomUUID().toString(),"Civil Law",8);
        lawyer.setVerificationStatus(VerificationStatus.VERIFIED);lawyer.updateConsultation(ConsultationType.BOTH,null,true);
        lawyer=lawyers.saveAndFlush(lawyer);token=tokens.issue(client.getUser());
    }
    Map<String,Object> body(){var b=new HashMap<String,Object>();b.put("lawyerId",lawyer.getId());b.put("submissionKey",UUID.randomUUID().toString());
        b.put("title","Synthetic property dispute");b.put("category","Property Law");b.put("description","Synthetic description used only for integration testing.");
        b.put("incidentDate","2025-01-01");b.put("location","Mumbai");b.put("additionalInformation","Test details");return b;}
    String create(Map<String,Object> b) throws Exception {
        var response=mvc.perform(post("/api/client/cases").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(b)))
            .andExpect(status().isCreated()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("status").value("SUBMITTED")).andExpect(jsonPath("id").value(org.hamcrest.Matchers.startsWith("CA_")))
            .andReturn().getResponse().getContentAsString();return json.readTree(response).get("id").asText();
    }
    @Test void persistsSubmissionAndReturnsOnlyOwnerScopedDtos() throws Exception {
        var b=body();b.put("clientId",other.getId());b.put("status","CLOSED");b.put("id","CA_999");String id=create(b);
        var saved=cases.findById(id).orElseThrow();assertThat(saved.getClient().getId()).isEqualTo(client.getId());
        assertThat(saved.getLawyer().getId()).isEqualTo(lawyer.getId());assertThat(saved.getStatus()).isEqualTo(CaseStatus.SUBMITTED);
        mvc.perform(get("/api/client/cases/"+id).header("Authorization","Bearer "+token)).andExpect(status().isOk())
            .andExpect(jsonPath("description").value(b.get("description"))).andExpect(jsonPath("passwordHash").doesNotExist()).andExpect(jsonPath("submissionKey").doesNotExist());
        mvc.perform(get("/api/client/cases").header("Authorization","Bearer "+token)).andExpect(status().isOk())
            .andExpect(jsonPath("total").value(1)).andExpect(jsonPath("items[0].description").doesNotExist());
    }
    @Test void hidesOtherClientsCasesAndRejectsWrongRolesAndAnonymous() throws Exception {
        String id=create(body());String otherToken=tokens.issue(other.getUser());
        mvc.perform(get("/api/client/cases/"+id).header("Authorization","Bearer "+otherToken)).andExpect(status().isNotFound());
        mvc.perform(get("/api/client/cases/CA_999999").header("Authorization","Bearer "+otherToken)).andExpect(status().isNotFound());
        mvc.perform(get("/api/client/cases").header("Authorization","Bearer "+otherToken)).andExpect(status().isOk()).andExpect(jsonPath("total").value(0));
        var admin=admins.saveAndFlush(new Admin(user(Role.ADMIN)));
        for(String denied:List.of(tokens.issue(lawyer.getUser()),tokens.issue(admin.getUser()))) {
            mvc.perform(get("/api/client/cases/"+id).header("Authorization","Bearer "+denied)).andExpect(status().isForbidden());
            mvc.perform(post("/api/client/cases").header("Authorization","Bearer "+denied).contentType("application/json").content(json.writeValueAsString(body()))).andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/client/cases")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/client/cases").contentType("application/json").content(json.writeValueAsString(body()))).andExpect(status().isUnauthorized());
    }
    @Test void retriesAreIdempotentAndChangedPayloadConflicts() throws Exception {
        var b=body();String id=create(b);
        mvc.perform(post("/api/client/cases").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(b)))
            .andExpect(status().isOk()).andExpect(jsonPath("id").value(id));
        b.put("description","Changed description must not create another case.");
        mvc.perform(post("/api/client/cases").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(b))).andExpect(status().isConflict());
        assertThat(cases.count()).isEqualTo(1);
    }
    @Test void allowsPendingUnavailableLawyersButRejectsInactiveAccounts() throws Exception {
        String id=create(body());
        lawyer.updateConsultation(ConsultationType.BOTH,null,false);lawyers.flush();create(body());
        lawyer.updateConsultation(ConsultationType.BOTH,null,true);lawyer.setVerificationStatus(VerificationStatus.PENDING_VERIFICATION);lawyers.flush();create(body());
        lawyer.setVerificationStatus(VerificationStatus.VERIFIED);lawyer.getUser().setActive(false);users.flush();reject(body(),409);
        var missing=body();missing.put("lawyerId","LI_999999");reject(missing,404);
        mvc.perform(get("/api/client/cases/"+id).header("Authorization","Bearer "+token)).andExpect(status().isOk());
    }
    void reject(Map<String,Object> b,int code) throws Exception {mvc.perform(post("/api/client/cases").header("Authorization","Bearer "+token)
        .contentType("application/json").content(json.writeValueAsString(b))).andExpect(status().is(code));}
    @Test void validatesFieldsDatesAndPagination() throws Exception {
        for(var invalid:List.of(Map.of("title","   "),Map.of("title","x".repeat(201)),Map.of("description","short"),Map.of("description","x".repeat(15001)),
            Map.of("category",""),Map.of("location",""),Map.of("incidentDate","2999-01-01"),Map.of("incidentDate","invalid"),Map.of("submissionKey","bad"),Map.of("lawyerId","1"))) {
            var b=body();b.putAll(invalid);reject(b,400);
        }
        for(var invalid:List.of(Map.of("page","-1"),Map.of("size","31"),Map.of("size","0"))) {
            var req=get("/api/client/cases").header("Authorization","Bearer "+token);invalid.forEach(req::param);mvc.perform(req).andExpect(status().isBadRequest());
        }
        var first=body();first.remove("incidentDate");first.remove("additionalInformation");create(first);create(body());
        mvc.perform(get("/api/client/cases").param("size","1").param("page","1").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andExpect(jsonPath("total").value(2)).andExpect(jsonPath("totalPages").value(2)).andExpect(jsonPath("items.length()").value(1));
    }
    @Test void submissionDoesNotEnableCompletionReviewsOrClientStatusChanges() throws Exception {
        String id=create(body());
        mvc.perform(put("/api/client/cases/"+id).header("Authorization","Bearer "+token).contentType("application/json").content("{\"status\":\"CLOSED\"}"))
            .andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+token).contentType("application/json")
            .content(json.writeValueAsString(Map.of("caseId",id,"rating",5,"comment","Cannot review a submitted case")))).andExpect(status().isForbidden());
    }
    @Test @Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentRetriesCreateExactlyOneCase() throws Exception {
        String payload=json.writeValueAsString(body());
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(4)) {
            var jobs=new ArrayList<java.util.concurrent.Callable<String>>();
            for(int i=0;i<4;i++)jobs.add(()->{
                var response=mvc.perform(post("/api/client/cases").header("Authorization","Bearer "+token)
                    .contentType("application/json").content(payload)).andReturn().getResponse();
                assertThat(response.getStatus()).isIn(200,201);
                return json.readTree(response.getContentAsString()).get("id").asText();
            });
            var ids=new HashSet<String>();
            for(var result:pool.invokeAll(jobs,30,java.util.concurrent.TimeUnit.SECONDS))ids.add(result.get());
            assertThat(ids).hasSize(1);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM legal_cases WHERE client_id=?",Long.class,client.getId())).isEqualTo(1);
        } finally {
            new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(status->{
                jdbc.update("DELETE FROM case_history WHERE case_id IN (SELECT id FROM legal_cases WHERE client_id=?)",client.getId());
                jdbc.update("DELETE FROM legal_cases WHERE client_id=?",client.getId());
                jdbc.update("DELETE FROM clients WHERE id IN (?,?)",client.getId(),other.getId());
                jdbc.update("DELETE FROM lawyers WHERE id=?",lawyer.getId());
                jdbc.update("DELETE FROM users WHERE id IN (?,?,?)",client.getUser().getId(),other.getUser().getId(),lawyer.getUser().getId());
            });
        }
    }
}
