package com.securelawyercloud.controller;

import com.securelawyercloud.ai.CaseRagService;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;

@RestController @Validated @PreAuthorize("hasRole('LAWYER')") @RequestMapping("/api/cases/{id}/rag")
public class CaseRagController {
 private final CaseRagService service;public CaseRagController(CaseRagService service){this.service=service;}
 @GetMapping public CaseRagService.View read(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String id){return service.read(user.getName(),id);}
 @PostMapping("/index") public CaseRagService.View index(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody IndexRequest body){return service.index(user.getName(),id,body.requestKey(),body.consent());}
 @PostMapping("/ask") public CaseRagService.Response ask(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Question body){return service.ask(user.getName(),id,body.question(),body.requestKey(),body.consent());}
 public record IndexRequest(@NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")String requestKey,boolean consent){}
 public record Question(@NotBlank @Size(max=1000)String question,@NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")String requestKey,boolean consent){}
}
