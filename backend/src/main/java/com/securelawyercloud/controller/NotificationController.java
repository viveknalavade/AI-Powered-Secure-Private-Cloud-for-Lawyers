package com.securelawyercloud.controller;
import com.securelawyercloud.service.NotificationService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;
import java.util.*;

@RestController @Validated @RequestMapping("/api/notifications") @PreAuthorize("hasAnyRole('CLIENT','LAWYER')")
public class NotificationController {
 private final NotificationService service;public NotificationController(NotificationService service){this.service=service;}
 @GetMapping public NotificationService.Inbox list(Authentication user,@RequestParam(defaultValue="false")boolean unread,@RequestParam(defaultValue="0") @Min(0) @Max(10000)int page){return service.list(user.getName(),unread,page);}
 @GetMapping("/count") public Map<String,Long> count(Authentication user){return Map.of("unreadCount",service.count(user.getName()));}
 @PostMapping("/{id}/read") public NotificationService.Item read(Authentication user,@PathVariable @Pattern(regexp="NI_[0-9]{3,}") @Size(max=32)String id){return service.read(user.getName(),id);}
 @PostMapping("/read-page") public Map<String,Boolean> page(Authentication user,@Valid @RequestBody ReadPage body){service.readPage(user.getName(),body.ids());return Map.of("success",true);}
 public record ReadPage(@NotNull @Size(min=1,max=10)List<@NotBlank @Pattern(regexp="NI_[0-9]{3,}") @Size(max=32)String> ids){}
}
