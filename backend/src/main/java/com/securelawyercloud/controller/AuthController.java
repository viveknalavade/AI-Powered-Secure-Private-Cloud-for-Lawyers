package com.securelawyercloud.controller;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth=auth; }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) { return auth.register(request); }
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }
    @GetMapping("/me")
    public AccountResponse me(Authentication principal) { return auth.me(principal.getName()); }
    @PostMapping("/logout")
    public Map<String,Object> logout(Authentication principal) {
        auth.logout(principal.getName());
        return Map.of("success",true,"message","Signed out. All existing sessions for this account have been revoked.");
    }
}
