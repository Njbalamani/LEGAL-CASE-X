package com.legalcasex.evidence;

import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.EvidenceCategory;
import com.legalcasex.common.enums.Enums.EvidenceStatus;
import com.legalcasex.evidence.dto.EvidenceDtos.CustodyRequest;
import com.legalcasex.evidence.dto.EvidenceDtos.CustodyResponse;
import com.legalcasex.evidence.dto.EvidenceDtos.EvidenceDownload;
import com.legalcasex.evidence.dto.EvidenceDtos.EvidenceResponse;
import com.legalcasex.evidence.dto.EvidenceDtos.EvidenceStatusRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/evidence")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
public class EvidenceController {

    private final EvidenceService evidenceService;

    public EvidenceController(EvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }

    @GetMapping
    public PageResponse<EvidenceResponse> list(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) EvidenceCategory category,
                                               @RequestParam(required = false) EvidenceStatus status,
                                               @RequestParam(required = false) Long caseId,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return evidenceService.list(keyword, category, status, caseId, page, size);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EvidenceResponse> register(
            @RequestParam Long caseId,
            @RequestParam(defaultValue = "OTHER") EvidenceCategory category,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate collectedDate,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String notes,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceService.register(
                caseId, category, title, description, collectedDate, location, notes, file));
    }

    @GetMapping("/{id}")
    public EvidenceResponse get(@PathVariable Long id, HttpServletRequest request) {
        return evidenceService.get(id, request.getRemoteAddr());
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable Long id,
                                                                         HttpServletRequest request) {
        EvidenceDownload download = evidenceService.download(id, request.getRemoteAddr());
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(download.contentType());
        } catch (Exception ex) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.resource());
    }

    @PatchMapping("/{id}/submit")
    public EvidenceResponse submit(@PathVariable Long id,
                                   @RequestBody(required = false) EvidenceStatusRequest request) {
        return evidenceService.submit(id, request);
    }

    @PatchMapping("/{id}/status")
    public EvidenceResponse status(@PathVariable Long id,
                                   @Valid @RequestBody EvidenceStatusRequest request) {
        return evidenceService.updateStatus(id, request);
    }

    @GetMapping("/{id}/custody")
    public PageResponse<CustodyResponse> custody(@PathVariable Long id,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return evidenceService.custody(id, page, size);
    }

    @PostMapping("/{id}/custody")
    public ResponseEntity<CustodyResponse> addCustody(@PathVariable Long id,
                                                      @Valid @RequestBody CustodyRequest request,
                                                      HttpServletRequest servletRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                evidenceService.addCustody(id, request, servletRequest.getRemoteAddr()));
    }
}
