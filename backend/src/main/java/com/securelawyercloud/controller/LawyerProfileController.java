package com.securelawyercloud.controller;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.entity.VerificationStatus;
import com.securelawyercloud.repository.LawyerDirectoryRepository;
import com.securelawyercloud.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @Validated
public class LawyerProfileController {
    private final AdminWorkspaceService admin;private final LawyerProfileService profiles; private final ProfilePhotoService photos; private final LawyerDirectoryRepository directory;
    public LawyerProfileController(LawyerProfileService profiles,ProfilePhotoService photos,LawyerDirectoryRepository directory,AdminWorkspaceService admin) {this.admin=admin;
        this.profiles=profiles;this.photos=photos;this.directory=directory;
    }
    @GetMapping("/api/lawyer/profile") @PreAuthorize("hasRole('LAWYER')")
    public LawyerProfileResponse mine(Authentication user) { return profiles.mine(user.getName()); }
    @PutMapping("/api/lawyer/profile") @PreAuthorize("hasRole('LAWYER')")
    public LawyerProfileResponse update(Authentication user,@Valid @RequestBody LawyerProfileUpdate request) { return profiles.update(user.getName(),request); }
    @PostMapping(value="/api/lawyer/profile/photo",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @PreAuthorize("hasRole('LAWYER')")
    public LawyerProfileResponse photo(Authentication user,@RequestParam MultipartFile file,@RequestParam @Min(0) long version) {
        return profiles.photo(user.getName(),version,photos.normalize(file));
    }
    @GetMapping("/api/lawyer/profile/photo") @PreAuthorize("hasRole('LAWYER')")
    public ResponseEntity<byte[]> ownPhoto(Authentication user) { return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(profiles.ownPhoto(user.getName())); }
    @GetMapping("/api/admin/lawyers") @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<LawyerProfileResponse> queue(@RequestParam(defaultValue="PENDING_VERIFICATION") String status,
        @RequestParam(defaultValue="0") @Min(0) @Max(10000) int page,@RequestParam(defaultValue="10") @Min(1) @Max(30) int size) {
        return directory.verificationQueue(status,page,size);
    }
    @PutMapping("/api/admin/lawyers/{id}/verification") @PreAuthorize("hasRole('ADMIN')")
    public LawyerProfileResponse verify(Authentication user,@PathVariable @Pattern(regexp="LI_[0-9]{2,}") String id,@Valid @RequestBody VerificationRequest request) {
        return admin.verify(user.getName(),id,request.status(),request.version());
    }
    public record VerificationRequest(@NotNull VerificationStatus status,@NotNull @Min(0) Long version) { }
}
