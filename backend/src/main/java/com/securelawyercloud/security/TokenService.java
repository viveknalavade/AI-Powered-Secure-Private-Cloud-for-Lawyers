package com.securelawyercloud.security;

import com.securelawyercloud.entity.User;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TokenService {
    public static final long LIFETIME_SECONDS = 900;
    private final JwtEncoder encoder;
    private final String issuer;
    public TokenService(JwtEncoder encoder, @Value("${app.jwt.issuer}") String issuer) {
        this.encoder=encoder; this.issuer=issuer;
    }
    public String issue(User user) {
        Instant now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer(issuer).subject(user.getId())
            .audience(List.of("secure-lawyer-cloud-api")).issuedAt(now).expiresAt(now.plusSeconds(LIFETIME_SECONDS))
            .id(UUID.randomUUID().toString()).claim("ver",user.getTokenVersion()).claim("role",user.getRole().name()).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
    }
}
