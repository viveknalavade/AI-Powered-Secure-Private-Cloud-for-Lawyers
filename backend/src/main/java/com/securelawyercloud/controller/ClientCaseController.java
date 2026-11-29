package com.securelawyercloud.controller;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.service.CaseService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController @RequestMapping("/api/client/cases") @Validated @PreAuthorize("hasRole('CLIENT')")
public class ClientCaseController {
    private static final org.slf4j.Logger audit=org.slf4j.LoggerFactory.getLogger(ClientCaseController.class);
    private final CaseService cases;
    public ClientCaseController(CaseService cases){this.cases=cases;}
    @PostMapping(consumes=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CaseResponse> submit(Authentication user,@Valid @RequestBody CaseSubmissionRequest request) {
        var result=cases.submit(user.getName(),request);
        // Service transaction has committed. Never log the title, narrative, or credentials.
        if(result.created()) audit.info("CASE_CREATED caseId={} actorId={}",result.item().id(),user.getName());
        return ResponseEntity.status(result.created()?201:200).location(URI.create("/api/client/cases/"+result.item().id()))
            .cacheControl(CacheControl.noStore()).body(result.item());
    }
    @GetMapping
    public PageResponse<CaseListItem> list(Authentication user,@RequestParam(defaultValue="0") @Min(0) @Max(10000) int page,
        @RequestParam(defaultValue="10") @Min(1) @Max(30) int size) {return cases.list(user.getName(),page,size);}
    @GetMapping("/{id}")
    public CaseResponse detail(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32) String id) {return cases.detail(user.getName(),id);}
}
