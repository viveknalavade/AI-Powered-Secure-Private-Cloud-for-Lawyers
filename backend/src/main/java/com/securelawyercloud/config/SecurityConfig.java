package com.securelawyercloud.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.securelawyercloud.security.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.time.Duration;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean SecretKey jwtKey(@Value("${app.jwt.secret}") String encoded) {
        try {
            byte[] bytes=Base64.getDecoder().decode(encoded);
            if(bytes.length<32) throw new IllegalArgumentException();
            return new SecretKeySpec(bytes,"HmacSHA256");
        } catch(IllegalArgumentException exception) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 random bytes encoded as Base64");
        }
    }
    @Bean JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }
    @Bean JwtDecoder jwtDecoder(SecretKey key,@Value("${app.jwt.issuer}") String issuer) {
        var decoder=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> claims=jwt -> {
            boolean valid=jwt.getSubject()!=null && jwt.getSubject().matches("UI_[0-9]{3,}")
                && jwt.getExpiresAt()!=null && jwt.getIssuedAt()!=null
                && jwt.getAudience().contains("secure-lawyer-cloud-api")
                && jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                && !jwt.getIssuedAt().isAfter(java.time.Instant.now().plusSeconds(30));
            return valid?OAuth2TokenValidatorResult.success():OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(Duration.ZERO),new JwtIssuerValidator(issuer),claims));
        return decoder;
    }
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean SecurityFilterChain security(HttpSecurity http, AccountJwtConverter converter,
            @Value("${app.auth.requests-per-minute}") int limit) throws Exception {
        // Tokens are explicitly sent in Authorization headers; no authentication cookies or HTTP session.
        http.csrf(csrf -> csrf.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(cache -> cache.disable()).formLogin(form -> form.disable()).httpBasic(basic -> basic.disable())
            .logout(logout -> logout.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET,"/","/index.html","/css/**","/js/**","/pages/**","/assets/**","/api/health").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/auth/register","/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/lawyers/*/photo").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/lawyers","/api/lawyers/**").authenticated()
                .requestMatchers(HttpMethod.POST,"/api/lawyers/*/reviews").hasRole("CLIENT")
                .requestMatchers(HttpMethod.GET,"/api/cases/*/documents","/api/documents/*/download","/api/cases/*/history").hasAnyRole("CLIENT","LAWYER")
                .requestMatchers(HttpMethod.GET,"/api/cases/*/ai").hasAnyRole("CLIENT","LAWYER")
                .requestMatchers(HttpMethod.POST,"/api/cases/*/ai/analyze").hasRole("LAWYER")
                .requestMatchers(HttpMethod.GET,"/api/cases/*/rag").hasRole("LAWYER")
                .requestMatchers(HttpMethod.GET,"/api/meetings").hasAnyRole("CLIENT","LAWYER")
                .requestMatchers(HttpMethod.GET,"/api/notifications","/api/notifications/count").hasAnyRole("CLIENT","LAWYER")
                .requestMatchers(HttpMethod.POST,"/api/notifications/*/read","/api/notifications/read-page").hasAnyRole("CLIENT","LAWYER")
                .requestMatchers(HttpMethod.POST,"/api/cases/*/rag/index","/api/cases/*/rag/ask").hasRole("LAWYER")
                .requestMatchers("/api/client/**").hasRole("CLIENT")
                .requestMatchers("/api/lawyer/**").hasRole("LAWYER")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/auth/me","/api/auth/logout").authenticated()
                .anyRequest().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter))
                .authenticationEntryPoint((req,res,error) -> writeError(res,401,"Please sign in with a valid session.")))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req,res,error) -> writeError(res,401,"Please sign in with a valid session."))
                .accessDeniedHandler((req,res,error) -> writeError(res,403,"You do not have permission to access this resource.")))
            .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'")))
            .addFilterBefore(new AuthRateLimitFilter(limit),UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(new JsonBodyLimitFilter(),AuthRateLimitFilter.class);
        return http.build();
    }
    private static void writeError(jakarta.servlet.http.HttpServletResponse response,int status,String message) throws java.io.IOException {
        response.setStatus(status); response.setContentType("application/json"); response.setHeader("Cache-Control","no-store");
        if(status==401) response.setHeader("WWW-Authenticate","Bearer");
        response.getWriter().write("{\"success\":false,\"message\":\""+message+"\"}");
    }
}
