package com.legalcasex.documents;

import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.DocumentAccessLevel;
import com.legalcasex.common.enums.Enums.DocumentCategory;
import com.legalcasex.documents.dto.DocumentDtos.AccessLogResponse;
import com.legalcasex.documents.dto.DocumentDtos.DocumentDownload;
import com.legalcasex.documents.dto.DocumentDtos.DocumentResponse;
import com.legalcasex.documents.dto.DocumentDtos.VersionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public PageResponse<DocumentResponse> list(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) DocumentCategory category,
                                               @RequestParam(required = false) Long caseId,
                                               @RequestParam(required = false) Long clientId,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return documentService.list(keyword, category, caseId, clientId, page, size);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long caseId,
            @RequestParam(required = false) Long clientId,
            @RequestParam(defaultValue = "OTHER") DocumentCategory category,
            @RequestParam(defaultValue = "CASE_TEAM") DocumentAccessLevel accessLevel,
            @RequestParam(required = false) String description) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.upload(caseId, clientId, category, accessLevel, description, file));
    }

    @GetMapping("/{id}")
    public DocumentResponse get(@PathVariable Long id) {
        return documentService.get(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable Long id,
                                                                         HttpServletRequest request) {
        return resourceResponse(documentService.download(id, request.getRemoteAddr(), false), false);
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<org.springframework.core.io.Resource> preview(@PathVariable Long id,
                                                                        HttpServletRequest request) {
        return resourceResponse(documentService.download(id, request.getRemoteAddr(), true), true);
    }

    @GetMapping("/{id}/versions")
    public List<VersionResponse> versions(@PathVariable Long id) {
        return documentService.versions(id);
    }

    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public ResponseEntity<VersionResponse> uploadVersion(@PathVariable Long id,
                                                         @RequestParam("file") MultipartFile file,
                                                         @RequestParam(required = false) String notes) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadVersion(id, notes, file));
    }

    @GetMapping("/{id}/access-log")
    public PageResponse<AccessLogResponse> accessLog(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return documentService.accessLog(id, page, size);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<org.springframework.core.io.Resource> resourceResponse(DocumentDownload download,
                                                                                  boolean inline) {
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(download.contentType());
        } catch (Exception ex) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(download.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.resource());
    }
}
