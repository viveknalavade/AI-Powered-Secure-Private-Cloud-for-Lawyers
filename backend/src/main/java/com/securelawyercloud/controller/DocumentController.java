package com.securelawyercloud.controller;

import com.securelawyercloud.document.DocumentService;
import com.securelawyercloud.dto.DocumentResponse;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController @Validated
public class DocumentController {
    private final DocumentService documents;
    public DocumentController(DocumentService documents){this.documents=documents;}
    @PostMapping(value="/api/client/cases/{id}/documents",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public List<DocumentResponse> upload(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") String id,@RequestParam("files") List<MultipartFile> files){return documents.upload(user.getName(),id,files);}
    @GetMapping("/api/cases/{id}/documents") @PreAuthorize("hasAnyRole('CLIENT','LAWYER')")
    public List<DocumentResponse> list(Authentication user,@PathVariable @Pattern(regexp="CA_[0-9]{3,}") String id){return documents.list(user.getName(),id);}
    @GetMapping("/api/documents/{id}/download") @PreAuthorize("hasAnyRole('CLIENT','LAWYER')")
    public ResponseEntity<byte[]> download(Authentication user,@PathVariable @Pattern(regexp="DI_[0-9]{3,}") String id){
        var d=documents.download(user.getName(),id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header("X-Content-Type-Options","nosniff")
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.name(),StandardCharsets.UTF_8).build().toString())
            .contentLength(d.bytes().length).body(d.bytes());
    }
}
