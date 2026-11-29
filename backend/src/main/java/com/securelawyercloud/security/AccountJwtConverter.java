package com.securelawyercloud.security;

import com.securelawyercloud.repository.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class AccountJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final UserRepository users;
    public AccountJwtConverter(UserRepository users) { this.users=users; }
    @Override public AbstractAuthenticationToken convert(Jwt jwt) {
        var user=users.findById(jwt.getSubject()).orElseThrow(() -> new InvalidBearerTokenException("Invalid token"));
        Object version=jwt.getClaims().get("ver");
        if (!user.isActive() || !(version instanceof Number number) || number.longValue()!=user.getTokenVersion()
            || !user.getRole().name().equals(jwt.getClaimAsString("role"))) {
            throw new InvalidBearerTokenException("Invalid token");
        }
        return new JwtAuthenticationToken(jwt,List.of(new SimpleGrantedAuthority("ROLE_"+user.getRole().name())),user.getId());
    }
}
