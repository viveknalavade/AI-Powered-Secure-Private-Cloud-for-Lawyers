package com.securelawyercloud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.service.AdminProvisioningService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="app.auth.requests-per-minute=1000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS",matches="true")
@Transactional
class AuthIntegrationTest {
    @DynamicPropertySource
    static void isolated(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL");
        if(url==null || !url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?"))
            throw new IllegalStateException("Authentication tests require an isolated test database");
        registry.add("spring.datasource.url",() -> url);
    }
    private static final String PASSWORD="Testing-only passphrase 2026!";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired AdminProvisioningService adminSetup;
    @Autowired JwtEncoder encoder;

    private Map<String,Object> registration(String role) {
        var data=new HashMap<String,Object>();
        data.put("fullName","Test Person"); data.put("email",UUID.randomUUID()+"@example.test");
        data.put("phone","9876543210"); data.put("password",PASSWORD); data.put("role",role);
        if(role.equals("LAWYER")) data.put("lawyer",Map.of("barRegistrationNumber",UUID.randomUUID().toString(),
            "specialization","Civil Law","yearsOfExperience",5));
        return data;
    }
    private String register(Map<String,Object> data) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }
    private String login(String email) throws Exception {
        String response=mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(json.writeValueAsString(Map.of("email",email,"password",PASSWORD))))
            .andExpect(status().isOk()).andExpect(jsonPath("expiresIn").value(900))
            .andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store")))
            .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("accessToken").asText();
    }
    @Test void missingPublicPageReturnsSanitizedNotFound() throws Exception {
        mvc.perform(get("/pages/missing-phase14.html"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("success").value(false))
            .andExpect(jsonPath("message").value("The requested resource was not found."))
            .andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store")));
    }
    @Test void oversizedLoginIsRejectedBeforeParsing() throws Exception {
        mvc.perform(post("/api/auth/login").servletPath("/api/auth/login")
                .contentType("application/json").content("x".repeat(65537)))
            .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("success").value(false));
    }
    @Test void browserPolicyUsesOnlyLocalStylesAndBlocksEmbedding() throws Exception {
        mvc.perform(get("/api/health"))
            .andExpect(header().string("Content-Security-Policy",org.hamcrest.Matchers.containsString("style-src 'self';")))
            .andExpect(header().string("X-Content-Type-Options","nosniff"))
            .andExpect(header().string("X-Frame-Options","DENY"));
    }
    @Test void createsClientAndStoresOnlyBcrypt() throws Exception {
        var data=registration("CLIENT");
        String response=register(data);
        var account=json.readTree(response);
        assertThat(account.get("userId").asText()).matches("UI_[0-9]{3,}");
        assertThat(account.get("profileId").asText()).matches("CI_[0-9]{3,}");
        assertThat(response).doesNotContain(PASSWORD,"passwordHash","tokenVersion");
        var saved=users.findByEmailIgnoreCase((String)data.get("email")).orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2a$12$");
        assertThat(passwords.matches(PASSWORD,saved.getPasswordHash())).isTrue();
    }
    @Test void createsPendingLawyerAndRequiresProfessionalDetails() throws Exception {
        var data=registration("LAWYER");
        String response=register(data);
        assertThat(json.readTree(response).get("verificationStatus").asText()).isEqualTo("PENDING_VERIFICATION");
        data.remove("lawyer"); data.put("email",UUID.randomUUID()+"@example.test");
        mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isBadRequest());
        assertThat(users.existsByEmailIgnoreCase((String)data.get("email"))).isFalse();
    }
    @Test void rejectsAdminSignupAndWeakOrOversizedUnicodePasswords() throws Exception {
        for(String role:List.of("ADMIN","UNKNOWN")) {
            var data=registration(role);
            mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest());
        }
        for(String password:List.of("short", "界".repeat(25))) {
            var data=registration("CLIENT"); data.put("password",password);
            mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest());
        }
    }
    @Test void enforcesAllNineRoleCombinations() throws Exception {
        for(String role:List.of("CLIENT","LAWYER","ADMIN")) {
            var data=registration(role); String email=(String)data.get("email");
            if(role.equals("ADMIN")) adminSetup.provision("Test Admin",email,"9876543210",PASSWORD);
            else register(data);
            String token=login(email);
            mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token))
                .andExpect(status().isOk()).andExpect(jsonPath("role").value(role));
            for(String target:List.of("CLIENT","LAWYER","ADMIN")) {
                mvc.perform(get("/api/"+target.toLowerCase(Locale.ROOT)+"/dashboard").header("Authorization","Bearer "+token))
                    .andExpect(status().is(role.equals(target)?200:403));
            }
        }
    }
    @Test void publicPagesWorkButMissingOrMalformedTokensFail() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(get("/pages/auth.html")).andExpect(status().isOk());
        mvc.perform(get("/api/client/dashboard")).andExpect(status().isUnauthorized()).andExpect(jsonPath("success").value(false));
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer broken.token.value"))
            .andExpect(status().isUnauthorized());
    }
    @Test void wrongAndUnknownCredentialsShareGenericFailure() throws Exception {
        var data=registration("CLIENT"); register(data);
        for(String email:List.of((String)data.get("email"),"missing@example.test")) {
            mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email",email,"password","Wrong passphrase 2026!"))))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("message").value("Invalid email or password."));
        }
    }
    @Test void logoutRevokesEveryExistingSessionAndNewLoginStillWorks() throws Exception {
        var data=registration("CLIENT"); register(data);
        String one=login((String)data.get("email")),two=login((String)data.get("email"));
        mvc.perform(post("/api/auth/logout").header("Authorization","Bearer "+one)).andExpect(status().isOk());
        for(String token:List.of(one,two)) mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+login((String)data.get("email"))))
            .andExpect(status().isOk());
    }
    @Test void disabledAccountCannotLoginOrUsePreviouslyIssuedToken() throws Exception {
        var data=registration("CLIENT"); register(data);
        String token=login((String)data.get("email"));
        var user=users.findByEmailIgnoreCase((String)data.get("email")).orElseThrow(); user.setActive(false); users.flush();
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(json.writeValueAsString(Map.of("email",data.get("email"),"password",PASSWORD))))
            .andExpect(status().isUnauthorized());
    }
    @Test void expiredWrongIssuerAndWrongRoleClaimsAreRejected() throws Exception {
        var data=registration("CLIENT"); var result=json.readTree(register(data));
        for(String mode:List.of("expired","issuer","role","missing-expiry")) {
            Instant now=Instant.now();
            var builder=JwtClaimsSet.builder().subject(result.get("userId").asText())
                .issuer(mode.equals("issuer")?"wrong":"secure-lawyer-cloud").audience(List.of("secure-lawyer-cloud-api"))
                .issuedAt(now.minusSeconds(120)).claim("ver",0).claim("role",mode.equals("role")?"ADMIN":"CLIENT");
            if(!mode.equals("missing-expiry")) builder.expiresAt(mode.equals("expired")?now.minusSeconds(60):now.plusSeconds(600));
            String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),builder.build())).getTokenValue();
            mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
        }
        String valid=login((String)data.get("email"));
        String[] parts=valid.split("\\.");
        String tampered=parts[0]+"."+parts[1]+"."+(parts[2].startsWith("A")?"B":"A")+parts[2].substring(1);
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+tampered)).andExpect(status().isUnauthorized());
    }
    @Test void duplicateEmailIsConflictAndDoesNotCreateSecondUser() throws Exception {
        var data=registration("CLIENT"); register(data);
        long before=users.count();
        data.put("email",((String)data.get("email")).toUpperCase(Locale.ROOT));
        mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isConflict());
        assertThat(users.count()).isEqualTo(before);
    }
}
