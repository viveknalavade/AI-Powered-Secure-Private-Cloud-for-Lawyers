package com.securelawyercloud.controller;
import com.securelawyercloud.service.LawyerCaseService;
import com.securelawyercloud.service.LawyerCaseService.*;
import com.securelawyercloud.dto.PageResponse;
import com.securelawyercloud.entity.CaseStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @Validated
public class LawyerCaseController {
    private final LawyerCaseService cases;
    public LawyerCaseController(LawyerCaseService cases){this.cases=cases;}
    @GetMapping("/api/lawyer/cases") @PreAuthorize("hasRole('LAWYER')")
    public PageResponse<Summary> list(Authentication u,@RequestParam(required=false) CaseStatus status,@RequestParam(defaultValue="0") @Min(0) @Max(10000) int page,@RequestParam(defaultValue="10") @Min(1) @Max(30) int size){return cases.list(u.getName(),status,page,size);}
    @GetMapping("/api/lawyer/case-stats") @PreAuthorize("hasRole('LAWYER')")
    public Stats stats(Authentication u){return cases.stats(u.getName());}
    @GetMapping("/api/lawyer/cases/{id}") @PreAuthorize("hasRole('LAWYER')")
    public Detail detail(Authentication u,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") String id){return cases.detail(u.getName(),id);}
    @PostMapping("/api/lawyer/cases/{id}/actions") @PreAuthorize("hasRole('LAWYER')")
    public Detail act(Authentication u,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") String id,@Valid @RequestBody Decision request){return cases.act(u.getName(),id,request.action(),request.version(),request.note());}
    @GetMapping("/api/cases/{id}/history") @PreAuthorize("hasAnyRole('CLIENT','LAWYER')")
    public List<Event> history(Authentication u,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") String id){return cases.history(u.getName(),id);}
    public record Decision(@NotNull Action action,@NotNull @Min(0) Long version,@Size(max=2000) String note){}
}
