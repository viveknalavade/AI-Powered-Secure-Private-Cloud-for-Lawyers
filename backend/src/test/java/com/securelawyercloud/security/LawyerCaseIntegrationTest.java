package com.securelawyercloud.security;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.dto.CaseSubmissionRequest;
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
class LawyerCaseIntegrationTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry){
        String url=System.getenv("DB_URL");if(url==null||!url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))throw new IllegalStateException("Use isolated MySQL");
    }
    @Autowired MockMvc mvc;@Autowired ObjectMapper json;@Autowired UserRepository users;@Autowired ClientRepository clients;
    @Autowired LawyerRepository lawyers;@Autowired LegalCaseRepository cases;@Autowired AdminRepository admins;@Autowired CaseHistoryRepository history;
    @Autowired TokenService tokens;@Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    Client client;Lawyer lawyer,other;LegalCase c;String token;
    static final String HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    User user(Role r){return users.saveAndFlush(new User("Synthetic "+r,UUID.randomUUID()+"@example.test","9876543210",HASH,r));}
    Lawyer lawyer(){var l=new Lawyer(user(Role.LAWYER),UUID.randomUUID().toString(),"Civil Law",5);l.setVerificationStatus(VerificationStatus.VERIFIED);return lawyers.saveAndFlush(l);}
    LegalCase newCase(Lawyer l){return cases.saveAndFlush(new LegalCase(client,l,new CaseSubmissionRequest(l.getId(),UUID.randomUUID().toString(),"Synthetic review case","Civil Law","Synthetic case description for testing",null,"Mumbai",null)));}
    @BeforeEach void setup(){client=clients.saveAndFlush(new Client(user(Role.CLIENT)));lawyer=lawyer();other=lawyer();c=newCase(lawyer);token=tokens.issue(lawyer.getUser());}
    org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder action(String action,long version)throws Exception{return post("/api/lawyer/cases/"+c.getId()+"/actions").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(Map.of("action",action,"version",version,"note","Synthetic client-visible note")));}
    @Test void listsOnlyAssignedCasesAndAccurateStatsWithoutChangingOnRead()throws Exception{
        newCase(other);
        mvc.perform(get("/api/lawyer/cases").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("total").value(1)).andExpect(jsonPath("items[0].description").doesNotExist());
        mvc.perform(get("/api/lawyer/case-stats").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("total").value(1)).andExpect(jsonPath("pending").value(1)).andExpect(jsonPath("clients").value(1));
        mvc.perform(get("/api/lawyer/cases/"+c.getId()).header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("caseDetails.status").value("SUBMITTED"));
        assertThat(c.getStatus()).isEqualTo(CaseStatus.SUBMITTED);assertThat(history.findByCaseIdOrderByCreatedAtAscIdAsc(c.getId())).isEmpty();
    }
    @Test void deniesOtherLawyersClientsAdminsAndAnonymous()throws Exception{
        mvc.perform(get("/api/lawyer/cases/"+c.getId()).header("Authorization","Bearer "+tokens.issue(other.getUser()))).andExpect(status().isNotFound());
        mvc.perform(post("/api/lawyer/cases/"+c.getId()+"/actions").header("Authorization","Bearer "+tokens.issue(other.getUser())).contentType("application/json").content("{\"action\":\"ACCEPT\",\"version\":0}")).andExpect(status().isNotFound());
        var admin=admins.saveAndFlush(new Admin(user(Role.ADMIN)));
        for(String denied:List.of(tokens.issue(client.getUser()),tokens.issue(admin.getUser())))
            mvc.perform(get("/api/lawyer/cases/"+c.getId()).header("Authorization","Bearer "+denied)).andExpect(status().isForbidden());
        mvc.perform(get("/api/lawyer/cases")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cases/"+c.getId()+"/history").header("Authorization","Bearer "+tokens.issue(other.getUser()))).andExpect(status().isNotFound());
    }
    @Test void reviewThenAcceptUpdatesClientStatusHistoryAndStats()throws Exception{
        mvc.perform(action("START_REVIEW",c.getVersion())).andExpect(status().isOk()).andExpect(jsonPath("caseDetails.status").value("UNDER_REVIEW"));
        mvc.perform(action("ACCEPT",c.getVersion())).andExpect(status().isOk()).andExpect(jsonPath("caseDetails.status").value("ACCEPTED"));
        mvc.perform(get("/api/client/cases/"+c.getId()).header("Authorization","Bearer "+tokens.issue(client.getUser()))).andExpect(status().isOk()).andExpect(jsonPath("status").value("ACCEPTED"));
        mvc.perform(get("/api/cases/"+c.getId()+"/history").header("Authorization","Bearer "+tokens.issue(client.getUser()))).andExpect(status().isOk()).andExpect(jsonPath("length()").value(2)).andExpect(jsonPath("[1].note").value("Synthetic client-visible note"));
        mvc.perform(get("/api/lawyer/case-stats").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("active").value(1)).andExpect(jsonPath("pending").value(0));
        mvc.perform(action("REJECT",c.getVersion())).andExpect(status().isConflict());
    }
    @Test void rejectIsFinalAndStaleRequestsFail()throws Exception{
        long version=c.getVersion();mvc.perform(action("REJECT",version)).andExpect(status().isOk()).andExpect(jsonPath("caseDetails.status").value("REJECTED"));
        mvc.perform(action("ACCEPT",version)).andExpect(status().isConflict());mvc.perform(action("ACCEPT",c.getVersion())).andExpect(status().isConflict());
        mvc.perform(get("/api/lawyer/cases").param("status","REJECTED").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("total").value(1));
        assertThat(history.findByCaseIdOrderByCreatedAtAscIdAsc(c.getId())).hasSize(1);
    }
    @Test void validatesInputAndAllowsPendingLawyerAcceptance()throws Exception{
        lawyer.setVerificationStatus(VerificationStatus.PENDING_VERIFICATION);lawyers.flush();
        for(String payload:List.of("{\"action\":\"CLOSED\",\"version\":0}","{\"action\":\"ACCEPT\"}",json.writeValueAsString(Map.of("action","REJECT","version",0,"note","x".repeat(2001)))))
            mvc.perform(post("/api/lawyer/cases/"+c.getId()+"/actions").header("Authorization","Bearer "+token).contentType("application/json").content(payload)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/lawyer/cases").param("status","UNKNOWN").header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/lawyer/cases").param("size","31").header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());
        mvc.perform(action("ACCEPT",c.getVersion())).andExpect(status().isOk());
    }
    @Test @Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentOpposingDecisionsHaveExactlyOneWinner()throws Exception{
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var jobs=List.<java.util.concurrent.Callable<Integer>>of(()->mvc.perform(action("ACCEPT",0)).andReturn().getResponse().getStatus(),()->mvc.perform(action("REJECT",0)).andReturn().getResponse().getStatus());
            var codes=new ArrayList<Integer>();for(var result:pool.invokeAll(jobs,30,java.util.concurrent.TimeUnit.SECONDS))codes.add(result.get());assertThat(codes).containsExactlyInAnyOrder(200,409);
            assertThat(history.findByCaseIdOrderByCreatedAtAscIdAsc(c.getId())).hasSize(1);
        }finally{new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(s->{
            jdbc.update("DELETE FROM case_history WHERE case_id=?",c.getId());jdbc.update("DELETE FROM legal_cases WHERE id=?",c.getId());
            jdbc.update("DELETE FROM clients WHERE id=?",client.getId());jdbc.update("DELETE FROM lawyers WHERE id IN (?,?)",lawyer.getId(),other.getId());
            jdbc.update("DELETE FROM users WHERE id IN (?,?,?)",client.getUser().getId(),lawyer.getUser().getId(),other.getUser().getId());
        });}
    }
}
