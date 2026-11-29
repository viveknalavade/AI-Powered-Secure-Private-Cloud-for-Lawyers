package com.securelawyercloud.service;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.exception.ApiException;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.security.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final ClientRepository clients;
    private final LawyerRepository lawyers;
    private final AdminRepository admins;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final String dummyHash;
    public AuthService(UserRepository users,ClientRepository clients,LawyerRepository lawyers,
                       AdminRepository admins,PasswordEncoder passwords,TokenService tokens) {
        this.users=users; this.clients=clients; this.lawyers=lawyers; this.admins=admins;
        this.passwords=passwords; this.tokens=tokens;
        dummyHash=passwords.encode(java.util.UUID.randomUUID().toString());
    }
    public static void validateNewPassword(String password) {
        if(password==null || password.codePointCount(0,password.length())<12
            || password.getBytes(StandardCharsets.UTF_8).length>72 || password.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,"Use a password of at least 12 characters and at most 72 UTF-8 bytes.");
        }
    }
    @Transactional
    public AccountResponse register(RegisterRequest request) {
        validateNewPassword(request.password());
        if(request.role()==RegisterRequest.PublicRole.LAWYER && request.lawyer()==null)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Lawyer professional details are required.");
        if(request.role()==RegisterRequest.PublicRole.CLIENT && request.lawyer()!=null)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Client registration cannot include a lawyer profile.");
        String email=request.email().strip().toLowerCase(Locale.ROOT);
        if(users.existsByEmailIgnoreCase(email)) throw new ApiException(HttpStatus.CONFLICT,"An account with these details already exists.");
        var user=users.save(new User(request.fullName(),email,request.phone(),passwords.encode(request.password()),Role.valueOf(request.role().name())));
        if(user.getRole()==Role.CLIENT) clients.save(new Client(user));
        else {
            var details=request.lawyer();
            var lawyer=new Lawyer(user,details.barRegistrationNumber(),details.specialization(),details.yearsOfExperience());
            lawyer.updateAddress(details.address(),details.city(),details.state());
            lawyer.updateProfessionalDetails(details.biography(),details.education(),details.professionalExperience(),details.languages());
            lawyer.updateConsultation(details.consultationType()==null?ConsultationType.BOTH:details.consultationType(),details.consultationFee(),false);
            lawyers.save(lawyer);
        }
        users.flush();
        return account(user);
    }
    @Transactional(readOnly=true)
    public LoginResponse login(LoginRequest request) {
        var user=users.findByEmailIgnoreCase(request.email().strip()).orElse(null);
        boolean withinLimit=request.password().getBytes(StandardCharsets.UTF_8).length<=72;
        // Do BCrypt work for unknown users too, keeping the same public failure response.
        boolean matches=passwords.matches(withinLimit?request.password():"invalid",user==null?dummyHash:user.getPasswordHash());
        if(!withinLimit || user==null || !matches || !user.isActive())
            throw new ApiException(HttpStatus.UNAUTHORIZED,"Invalid email or password.");
        var account=account(user);
        return new LoginResponse(tokens.issue(user),"Bearer",TokenService.LIFETIME_SECONDS,account);
    }
    @Transactional(readOnly=true)
    public AccountResponse me(String userId) {
        return account(users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,"Please sign in again.")));
    }
    private AccountResponse account(User user) {
        String profileId;
        VerificationStatus verification=null;
        switch(user.getRole()) {
            case CLIENT -> profileId=clients.findByUserId(user.getId()).orElseThrow().getId();
            case LAWYER -> { var profile=lawyers.findByUserId(user.getId()).orElseThrow(); profileId=profile.getId(); verification=profile.getVerificationStatus(); }
            case ADMIN -> profileId=admins.findByUserId(user.getId()).orElseThrow().getId();
            default -> throw new IllegalStateException("Unsupported account role");
        }
        return new AccountResponse(user.getId(),profileId,user.getFullName(),user.getEmail(),user.getRole(),verification);
    }
    @Transactional
    public void logout(String userId) {
        var user=users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,"Please sign in again."));
        user.revokeTokens();
        users.flush();
    }
}
