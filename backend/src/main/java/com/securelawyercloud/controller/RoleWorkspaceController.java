package com.securelawyercloud.controller;

import com.securelawyercloud.dto.AccountResponse;
import com.securelawyercloud.service.AuthService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Phase 3 role-specific account landing endpoints, not later case dashboards. */
@RestController
public class RoleWorkspaceController {
    private final AuthService auth;
    public RoleWorkspaceController(AuthService auth) { this.auth=auth; }
    @GetMapping("/api/client/dashboard") @PreAuthorize("hasRole('CLIENT')")
    public AccountResponse client(Authentication principal) { return auth.me(principal.getName()); }
    @GetMapping("/api/lawyer/dashboard") @PreAuthorize("hasRole('LAWYER')")
    public AccountResponse lawyer(Authentication principal) { return auth.me(principal.getName()); }
    @GetMapping("/api/admin/dashboard") @PreAuthorize("hasRole('ADMIN')")
    public AccountResponse admin(Authentication principal) { return auth.me(principal.getName()); }
}
