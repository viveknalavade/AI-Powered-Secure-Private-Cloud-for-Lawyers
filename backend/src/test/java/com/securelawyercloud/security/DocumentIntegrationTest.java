package com.securelawyercloud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.document.*;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockMultipartFile;
import java.util.*;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS",matches="true")
class DocumentIntegrationTest {
    static Path storage;
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry)throws Exception{
        String url=System.getenv("DB_URL");
        if(url==null || !url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))throw new IllegalStateException("Use isolated MySQL");
        storage=Files.createTempDirectory("slc-document-test-");registry.add("app.documents.storage",()->storage.toString());
    }
    @Autowired MockMvc mvc;@Autowired ObjectMapper json;@Autowired UserRepository users;@Autowired ClientRepository clients;
    @Autowired LawyerRepository lawyers;@Autowired LegalCaseRepository cases;@Autowired AdminRepository admins;@Autowired CaseDocumentRepository documents;
    @Autowired TokenService tokens;@MockitoSpyBean EncryptedDocumentStore store;
    Client client,other;Lawyer lawyer,unrelated;LegalCase legalCase;String token;byte[] pdfBytes;
    static final String HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    User user(Role r){return users.saveAndFlush(new User("Synthetic",UUID.randomUUID()+"@example.test","9876543210",HASH,r));}
    Lawyer lawyer(){return lawyers.saveAndFlush(new Lawyer(user(Role.LAWYER),UUID.randomUUID().toString(),"Civil Law",5));}
    @BeforeEach void setup()throws Exception{
        pdfBytes=com.securelawyercloud.document.DocumentSecurityTest.pdf();
        client=clients.saveAndFlush(new Client(user(Role.CLIENT)));other=clients.saveAndFlush(new Client(user(Role.CLIENT)));lawyer=lawyer();unrelated=lawyer();
        legalCase=cases.saveAndFlush(new LegalCase(client,lawyer,new CaseSubmissionRequest(lawyer.getId(),UUID.randomUUID().toString(),"Synthetic case","Civil Law","Synthetic confidential case description",null,"Mumbai",null)));
        token=tokens.issue(client.getUser());
    }
    MockMultipartFile file()throws Exception{return new MockMultipartFile("files","evidence.pdf","application/pdf",pdfBytes.clone());}
    String upload()throws Exception{
        var result=mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").file(file()).header("Authorization","Bearer "+token))
            .andExpect(status().isCreated()).andExpect(jsonPath("[0].id").value(org.hamcrest.Matchers.startsWith("DI_")))
            .andExpect(jsonPath("[0].storageName").doesNotExist()).andExpect(jsonPath("[0].nonce").doesNotExist()).andReturn().getResponse();
        return json.readTree(result.getContentAsString()).get(0).get("id").asText();
    }
    @Test void encryptsOnDiskAndDownloadsOriginalBytesForBothParticipants()throws Exception{
        String id=upload();var d=documents.findById(id).orElseThrow();byte[] disk=Files.readAllBytes(storage.resolve(d.getStorageName()));
        assertThat(disk).isNotEqualTo(file().getBytes());assertThat(disk.length).isEqualTo(file().getBytes().length+16);
        for(String allowed:List.of(token,tokens.issue(lawyer.getUser())))
            mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+allowed)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control","no-store")).andExpect(header().string("Content-Disposition",org.hamcrest.Matchers.startsWith("attachment;")))
                .andExpect(content().bytes(file().getBytes()));
        mvc.perform(get("/api/cases/"+legalCase.getId()+"/documents").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andExpect(jsonPath("[0].encryptionStatus").value("AES_256_GCM"));
    }
    @Test void rejectsOtherParticipantsAdminsAndAnonymous()throws Exception{
        String id=upload();var admin=admins.saveAndFlush(new Admin(user(Role.ADMIN)));
        for(String denied:List.of(tokens.issue(other.getUser()),tokens.issue(unrelated.getUser()))) {
            mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+denied)).andExpect(status().isNotFound());
            mvc.perform(get("/api/cases/"+legalCase.getId()+"/documents").header("Authorization","Bearer "+denied)).andExpect(status().isNotFound());
        }
        mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").file(file()).header("Authorization","Bearer "+tokens.issue(other.getUser()))).andExpect(status().isNotFound());
        for(String denied:List.of(tokens.issue(admin.getUser()),tokens.issue(lawyer.getUser())))
            mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").file(file()).header("Authorization","Bearer "+denied)).andExpect(status().isForbidden());
        mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+tokens.issue(admin.getUser()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/documents/"+id+"/download")).andExpect(status().isUnauthorized());
        mvc.perform(get("/.private-documents/"+documents.findById(id).orElseThrow().getStorageName())).andExpect(status().isUnauthorized());
        client.getUser().setActive(false);users.flush();
        mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
    }
    @Test void rejectsTamperedAndMissingCiphertextWithoutReturningBytes()throws Exception{
        String id=upload();var d=documents.findById(id).orElseThrow();Path path=storage.resolve(d.getStorageName());byte[] bytes=Files.readAllBytes(path);bytes[0]^=1;Files.write(path,bytes);
        mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+token)).andExpect(status().isConflict()).andExpect(content().contentTypeCompatibleWith("application/json"));
        Files.delete(path);mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+token)).andExpect(status().isConflict());
    }
    @Test void batchValidationIsAtomicAndDuplicateFilenamesAreSafe()throws Exception{
        mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").file(file()).file(new MockMultipartFile("files","bad.exe","application/pdf",new byte[]{1}))
            .header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());assertThat(documents.count()).isZero();
        mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").file(file()).file(file()).header("Authorization","Bearer "+token)).andExpect(status().isCreated());
        var saved=documents.findAll();assertThat(saved).hasSize(2);assertThat(saved.get(0).getStorageName()).isNotEqualTo(saved.get(1).getStorageName());
        assertThat(Files.readAllBytes(storage.resolve(saved.get(0).getStorageName()))).isNotEqualTo(Files.readAllBytes(storage.resolve(saved.get(1).getStorageName())));
    }
    @Test void rollbackRemovesCiphertextAndStorageFailureRollsBackBatch()throws Exception{
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        doAnswer(invocation->{if(calls.incrementAndGet()==2)throw new java.io.IOException("synthetic storage failure");return invocation.callRealMethod();}).when(store).write(anyString(),any(byte[].class));
        mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").file(file()).file(file()).header("Authorization","Bearer "+token)).andExpect(status().isServiceUnavailable());
        TestTransaction.flagForRollback();TestTransaction.end();
        assertThat(documents.count()).isZero();try(var files=Files.list(storage)){assertThat(files.count()).isZero();}
    }
    @Test void validatesBatchLimitsMissingFilesAndMetadataIntegrity()throws Exception{
        var tooMany=multipart("/api/client/cases/"+legalCase.getId()+"/documents");tooMany.header("Authorization","Bearer "+token);
        for(int i=0;i<6;i++)tooMany.file(file());mvc.perform(tooMany).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/client/cases/"+legalCase.getId()+"/documents").header("Authorization","Bearer "+token)).andExpect(status().isBadRequest());
        String id=upload();var d=documents.findById(id).orElseThrow();
        var checksum=CaseDocument.class.getDeclaredField("checksum");checksum.setAccessible(true);checksum.set(d,"00".repeat(32));documents.flush();
        mvc.perform(get("/api/documents/"+id+"/download").header("Authorization","Bearer "+token)).andExpect(status().isConflict());
    }
}
