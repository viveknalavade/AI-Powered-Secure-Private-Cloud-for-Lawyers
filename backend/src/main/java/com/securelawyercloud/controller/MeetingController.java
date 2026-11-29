package com.securelawyercloud.controller;
import com.securelawyercloud.service.MeetingService;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;

@RestController @Validated
public class MeetingController {
 private final MeetingService service;public MeetingController(MeetingService service){this.service=service;}
 @GetMapping("/api/meetings") @PreAuthorize("hasAnyRole('CLIENT','LAWYER')")
 public MeetingService.PageView list(Authentication user,@RequestParam(required=false) @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String caseId,@RequestParam(defaultValue="true")boolean upcoming,@RequestParam(defaultValue="0") @Min(0) @Max(10000)int page){return service.list(user.getName(),caseId,upcoming,page);}
 @PostMapping("/api/lawyer/cases/{id}/meetings") @PreAuthorize("hasRole('LAWYER')")
 public MeetingService.View create(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Create body){return service.create(user.getName(),id,body.requestKey(),body.schedule());}
 @PutMapping("/api/lawyer/meetings/{id}") @PreAuthorize("hasRole('LAWYER')")
 public MeetingService.View change(Authentication user,@PathVariable @Pattern(regexp="MI_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Change body){return service.change(user.getName(),id,body.version(),body.schedule());}
 @PostMapping("/api/lawyer/meetings/{id}/actions") @PreAuthorize("hasRole('LAWYER')")
 public MeetingService.View lawyerAction(Authentication user,@PathVariable @Pattern(regexp="MI_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Action body){return service.act(user.getName(),id,body.version(),body.action(),body.note(),true);}
 @PostMapping("/api/client/meetings/{id}/actions") @PreAuthorize("hasRole('CLIENT')")
 public MeetingService.View clientAction(Authentication user,@PathVariable @Pattern(regexp="MI_[0-9]{3,}") @Size(max=32)String id,@Valid @RequestBody Action body){return service.act(user.getName(),id,body.version(),body.action(),body.note(),false);}
 public record Create(@NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")String requestKey,@NotNull @Valid MeetingService.Schedule schedule){}
 public record Change(@NotNull @Min(0)Long version,@NotNull @Valid MeetingService.Schedule schedule){}
 public record Action(@NotNull @Min(0)Long version,@NotBlank String action,@Size(max=1000)String note){}
}
