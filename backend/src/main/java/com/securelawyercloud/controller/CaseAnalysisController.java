package com.securelawyercloud.controller;
import com.securelawyercloud.ai.CaseAnalysisService;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;
@RestController @Validated @RequestMapping("/api/cases/{id}/ai")
public class CaseAnalysisController {
 private final CaseAnalysisService service;public CaseAnalysisController(CaseAnalysisService service){this.service=service;}
 @GetMapping @PreAuthorize("hasAnyRole('CLIENT','LAWYER')")
 public CaseAnalysisService.View read(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String id){return service.read(user.getName(),id);}
 @PostMapping("/analyze") @PreAuthorize("hasRole('LAWYER')")
 public CaseAnalysisService.View analyze(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Request request){return service.analyze(user.getName(),id,request.requestKey(),request.consent());}
 public record Request(@NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")String requestKey,boolean consent){}
}
