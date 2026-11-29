package com.securelawyercloud.controller;
import com.securelawyercloud.service.AdminWorkspaceService;
import com.securelawyercloud.entity.Role;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;
@RestController @Validated @PreAuthorize("hasRole('ADMIN')") @RequestMapping("/api/admin")
public class AdminWorkspaceController {
 private final AdminWorkspaceService service;public AdminWorkspaceController(AdminWorkspaceService service){this.service=service;}
 @GetMapping("/overview") public AdminWorkspaceService.Overview overview(Authentication user){return service.overview(user.getName());}
 @GetMapping("/users") public AdminWorkspaceService.Accounts users(Authentication user,@RequestParam(required=false) @Size(max=100)String q,@RequestParam(required=false)Role role,@RequestParam(required=false)Boolean active,@RequestParam(defaultValue="0") @Min(0) @Max(10000)int page){return service.list(user.getName(),q,role,active,page);}
 @PutMapping("/users/{id}/status") public AdminWorkspaceService.Account status(Authentication user,@PathVariable @Pattern(regexp="UI_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Change body){return service.status(user.getName(),id,body.active(),body.version(),body.reason());}
 @GetMapping("/activity") public AdminWorkspaceService.Events activity(Authentication user,@RequestParam(defaultValue="0") @Min(0) @Max(10000)int page){return service.events(user.getName(),page);}
 public record Change(@NotNull Boolean active,@NotNull @Min(0)Long version,@NotBlank @Size(max=300)String reason){}
}
