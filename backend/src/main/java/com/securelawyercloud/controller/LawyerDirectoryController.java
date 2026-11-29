package com.securelawyercloud.controller;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.repository.LawyerDirectoryRepository;
import com.securelawyercloud.service.LawyerProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/lawyers") @Validated
public class LawyerDirectoryController {
    private final LawyerDirectoryRepository directory;
    private final LawyerProfileService profiles;
    public LawyerDirectoryController(LawyerDirectoryRepository directory,LawyerProfileService profiles) { this.directory=directory;this.profiles=profiles; }
    @GetMapping @PreAuthorize("isAuthenticated()")
    public PageResponse<LawyerProfileResponse> search(@RequestParam(required=false) @Size(max=100) String q,
        @RequestParam(required=false) @Size(max=100) String specialization,@RequestParam(required=false) @Size(max=100) String location,
        @RequestParam(required=false) @Min(0) @Max(80) Integer minExperience,
        @RequestParam(required=false) @DecimalMin("0") @DecimalMax("5") Double minRating,
        @RequestParam(required=false) Boolean available,@RequestParam(required=false) String consultationType,
        @RequestParam(defaultValue="MOST_RELEVANT") String sort,@RequestParam(defaultValue="0") @Min(0) @Max(10000) int page,
        @RequestParam(defaultValue="9") @Min(1) @Max(30) int size) {
        return directory.search(q,specialization,location,minExperience,minRating,available,consultationType,sort,page,size);
    }
    @GetMapping("/{id}") @PreAuthorize("isAuthenticated()")
    public LawyerProfileResponse profile(@PathVariable @Pattern(regexp="LI_[0-9]{2,}") String id) { return directory.profile(id,true); }
    @GetMapping("/{id}/reviews") @PreAuthorize("isAuthenticated()")
    public PageResponse<ReviewResponse> reviews(@PathVariable @Pattern(regexp="LI_[0-9]{2,}") String id,
        @RequestParam(defaultValue="0") @Min(0) @Max(10000) int page,@RequestParam(defaultValue="5") @Min(1) @Max(30) int size) {
        directory.profile(id,true);return directory.reviews(id,page,size);
    }
    @PostMapping("/{id}/reviews") @PreAuthorize("hasRole('CLIENT')") @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse review(Authentication user,@PathVariable @Pattern(regexp="LI_[0-9]{2,}") String id,@Valid @RequestBody ReviewRequest request) {
        return profiles.review(user.getName(),id,request);
    }
    @GetMapping("/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable @Pattern(regexp="LI_[0-9]{2,}") String id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore()).body(profiles.photo(id,true));
    }
}
