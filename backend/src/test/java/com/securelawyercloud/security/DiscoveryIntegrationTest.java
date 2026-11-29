package com.securelawyercloud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.service.CompletedCaseEligibility;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockMultipartFile;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS",matches="true")
class DiscoveryIntegrationTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL");
        if(url==null || !url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))
            throw new IllegalStateException("Discovery tests require an isolated database");
        registry.add("spring.datasource.url",()->url);
    }
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users;
    @Autowired ClientRepository clients; @Autowired LawyerRepository lawyers; @Autowired AdminRepository admins;
    @Autowired TokenService tokens;
    @Autowired LegalCaseRepository cases;
    // Test-only completed-case adapter. The production adapter always denies until case management exists.
    @MockitoBean CompletedCaseEligibility eligibility;
    private static final String HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    User clientUser,adminUser; Client client; String clientToken,adminToken;
    @BeforeEach void setup() {
        clientUser=user("Client",Role.CLIENT);client=clients.saveAndFlush(new Client(clientUser));
        adminUser=user("Admin",Role.ADMIN);admins.saveAndFlush(new Admin(adminUser));
        clientToken=tokens.issue(clientUser);adminToken=tokens.issue(adminUser);
    }
    User user(String name,Role role) { return users.saveAndFlush(new User(name,UUID.randomUUID()+"@example.test","9876543210",HASH,role)); }
    Lawyer lawyer(String name,String specialization,String city,int experience,boolean verified,boolean available) {
        var l=new Lawyer(user(name,Role.LAWYER),UUID.randomUUID().toString(),specialization,experience);
        l.updateAddress("Office",city,"State");l.updateProfessionalDetails("Biography","Law degree","Practice experience","English, Hindi");
        l.updateConsultation(ConsultationType.BOTH,new java.math.BigDecimal("1000.00"),available);
        if(verified)l.setVerificationStatus(VerificationStatus.VERIFIED);
        return lawyers.saveAndFlush(l);
    }
    Map<String,Object> update(Lawyer l) {
        var data=new HashMap<String,Object>();
        data.put("version",l.getVersion());data.put("specialization",l.getSpecialization());data.put("yearsOfExperience",l.getYearsOfExperience());
        data.put("biography",l.getBiography());data.put("education",l.getEducation());data.put("professionalExperience",l.getProfessionalExperience());
        data.put("city",l.getCity());data.put("consultationType","BOTH");data.put("available",true);
        return data;
    }
    @Test void discoveryShowsAllActiveLawyersWithHonestStatusAndNoPrivateFields() throws Exception {
        var approved=lawyer("Approved","Civil Law","Delhi",5,true,true);
        var pending=lawyer("Pending","Civil Law","Delhi",5,false,true);
        var disabled=lawyer("Disabled","Civil Law","Delhi",5,true,true);
        disabled.getUser().setActive(false);users.flush();
        mvc.perform(get("/api/lawyers").header("Authorization","Bearer "+clientToken)).andExpect(status().isOk())
            .andExpect(jsonPath("total").value(2)).andExpect(jsonPath("items[0].id").value(approved.getId()))
            .andExpect(jsonPath("items[0].email").doesNotExist()).andExpect(jsonPath("items[0].userId").doesNotExist())
            .andExpect(jsonPath("items[0].passwordHash").doesNotExist());
        for(var hidden:List.of(disabled))mvc.perform(get("/api/lawyers/"+hidden.getId()).header("Authorization","Bearer "+clientToken)).andExpect(status().isNotFound());
        mvc.perform(get("/api/lawyers/"+pending.getId()).header("Authorization","Bearer "+clientToken)).andExpect(status().isOk()).andExpect(jsonPath("verificationStatus").value("PENDING_VERIFICATION"));
        mvc.perform(get("/api/lawyers")).andExpect(status().isUnauthorized());
    }
    @Test void combinesFiltersAndUsesStablePagination() throws Exception {
        var senior=lawyer("Asha","Family Law","Mumbai",15,true,true);
        lawyer("Beena","Family Law","Mumbai",3,true,false);
        lawyer("Chandra","Civil Law","Delhi",20,true,true);
        mvc.perform(get("/api/lawyers").param("specialization","Family Law").param("location","mumb").param("minExperience","10")
            .param("available","true").param("consultationType","ONLINE").header("Authorization","Bearer "+clientToken))
            .andExpect(status().isOk()).andExpect(jsonPath("total").value(1)).andExpect(jsonPath("items[0].id").value(senior.getId()));
        mvc.perform(get("/api/lawyers").param("sort","MOST_EXPERIENCED").param("size","1").param("page","1")
            .header("Authorization","Bearer "+clientToken)).andExpect(status().isOk()).andExpect(jsonPath("totalPages").value(3))
            .andExpect(jsonPath("items[0].fullName").value("Asha"));
        mvc.perform(get("/api/lawyers").param("q","%").header("Authorization","Bearer "+clientToken))
            .andExpect(status().isOk()).andExpect(jsonPath("total").value(0));
        for(var invalid:List.of(Map.of("page","-1"),Map.of("size","1000"),Map.of("sort","id; DROP TABLE users"),Map.of("minRating","6"))) {
            var request=get("/api/lawyers").header("Authorization","Bearer "+clientToken);invalid.forEach(request::param);
            mvc.perform(request).andExpect(status().isBadRequest());
        }
    }
    @Test void editingIsOwnerOnlyAndCredentialChangesReturnToPending() throws Exception {
        var own=lawyer("Owner","Civil Law","Delhi",5,true,true);
        var other=lawyer("Other","Civil Law","Delhi",5,true,true);
        var data=update(own);data.put("specialization","Cyber Law");
        mvc.perform(put("/api/lawyer/profile").header("Authorization","Bearer "+clientToken).contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isForbidden());
        String token=tokens.issue(own.getUser());
        mvc.perform(put("/api/lawyer/profile").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isOk()).andExpect(jsonPath("id").value(own.getId())).andExpect(jsonPath("verificationStatus").value("PENDING_VERIFICATION"));
        assertThat(other.getSpecialization()).isEqualTo("Civil Law");
        mvc.perform(put("/api/lawyer/profile").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/lawyers/"+own.getId()).header("Authorization","Bearer "+clientToken)).andExpect(status().isOk());
    }
    @Test void onlyAdminsVerifyAndStaleUpdatesFail() throws Exception {
        var pending=lawyer("Pending","Civil Law","Delhi",5,false,true);
        String body=json.writeValueAsString(Map.of("status","VERIFIED","version",pending.getVersion()));
        mvc.perform(put("/api/admin/lawyers/"+pending.getId()+"/verification").header("Authorization","Bearer "+tokens.issue(pending.getUser()))
            .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/lawyers").header("Authorization","Bearer "+adminToken)).andExpect(status().isOk()).andExpect(jsonPath("total").value(1));
        mvc.perform(put("/api/admin/lawyers/"+pending.getId()+"/verification").header("Authorization","Bearer "+adminToken)
            .contentType("application/json").content(body)).andExpect(status().isOk());
        mvc.perform(get("/api/lawyers/"+pending.getId()).header("Authorization","Bearer "+clientToken)).andExpect(status().isOk());
        mvc.perform(put("/api/admin/lawyers/"+pending.getId()+"/verification").header("Authorization","Bearer "+adminToken)
            .contentType("application/json").content(body)).andExpect(status().isConflict());
    }
    @Test void realReviewsAreDeniedWithoutCompletedCaseEvidence() throws Exception {
        var lawyer=lawyer("Lawyer","Civil Law","Delhi",5,true,true);
        mvc.perform(post("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+clientToken)
            .contentType("application/json").content("{\"caseId\":\"CA_001\",\"rating\":5,\"comment\":\"Review\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+clientToken))
            .andExpect(status().isOk()).andExpect(jsonPath("total").value(0));
    }
    @Test void eligibleAdapterEnablesReviewAggregationAndRejectsDuplicates() throws Exception {
        var lawyer=lawyer("Reviewed Lawyer","Civil Law","Delhi",5,true,true);
        var fixture=cases.saveAndFlush(new LegalCase(client,lawyer,new com.securelawyercloud.dto.CaseSubmissionRequest(
            lawyer.getId(),UUID.randomUUID().toString(),"Test case","Civil Law","Synthetic case for review adapter testing",null,"Delhi",null)));
        when(eligibility.mayReview(client.getId(),lawyer.getId(),fixture.getId())).thenReturn(true);
        String body=json.writeValueAsString(Map.of("caseId",fixture.getId(),"rating",4,"comment","Helpful explanation"));
        mvc.perform(post("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+clientToken).contentType("application/json").content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("id").value(org.hamcrest.Matchers.startsWith("RI_")));
        mvc.perform(post("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+clientToken).contentType("application/json").content(body))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/lawyers").param("minRating","4").param("sort","HIGHEST_RATED").header("Authorization","Bearer "+clientToken))
            .andExpect(status().isOk()).andExpect(jsonPath("total").value(1)).andExpect(jsonPath("items[0].averageRating").value(4.0));
        mvc.perform(get("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+clientToken))
            .andExpect(status().isOk()).andExpect(jsonPath("items[0].clientId").doesNotExist()).andExpect(jsonPath("items[0].caseId").doesNotExist());
        mvc.perform(post("/api/lawyers/"+lawyer.getId()+"/reviews").header("Authorization","Bearer "+clientToken)
            .contentType("application/json").content("{\"caseId\":\"CA_902\",\"rating\":6,\"comment\":\"Invalid\"}"))
            .andExpect(status().isBadRequest());
    }
    @Test void validatesPhotoBytesAndOnlyPublishesVerifiedPhotos() throws Exception {
        var lawyer=lawyer("Photo Lawyer","Civil Law","Delhi",5,false,true);
        String token=tokens.issue(lawyer.getUser());
        mvc.perform(multipart("/api/lawyer/profile/photo").file(new MockMultipartFile("file","photo.png","image/png","not an image".getBytes()))
            .param("version","0").header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());
        var output=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2,2,java.awt.image.BufferedImage.TYPE_INT_RGB),"png",output);
        mvc.perform(multipart("/api/lawyer/profile/photo").file(new MockMultipartFile("file","../../photo.png","image/png",output.toByteArray()))
            .param("version",String.valueOf(lawyer.getVersion())).header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andExpect(jsonPath("hasPhoto").value(true));
        mvc.perform(get("/api/lawyers/"+lawyer.getId()+"/photo")).andExpect(status().isNotFound());
        lawyer.setVerificationStatus(VerificationStatus.VERIFIED);lawyers.flush();
        mvc.perform(get("/api/lawyers/"+lawyer.getId()+"/photo")).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
    }
}
