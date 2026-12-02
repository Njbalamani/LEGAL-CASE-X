package com.legalcasex.cases;

import com.legalcasex.cases.dto.CaseDtos.AssignLawyerRequest;
import com.legalcasex.cases.dto.CaseDtos.CaseRequest;
import com.legalcasex.cases.dto.CaseDtos.CaseResponse;
import com.legalcasex.cases.dto.CaseDtos.CaseSummary;
import com.legalcasex.cases.dto.CaseDtos.StatusUpdateRequest;
import com.legalcasex.cases.dto.CaseDtos.TimelineResponse;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.CaseCategory;
import com.legalcasex.common.enums.Enums.CaseStatus;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping
    public PageResponse<CaseResponse> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) CaseStatus status,
                                           @RequestParam(required = false) CaseCategory category,
                                           @RequestParam(required = false) Long clientId,
                                           @RequestParam(required = false) Long lawyerId,
                                           @RequestParam(required = false) Long courtId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return caseService.list(keyword, status, category, clientId, lawyerId, courtId, page, size);
    }

    @GetMapping("/options")
    public List<CaseSummary> options() {
        return caseService.options();
    }

    @GetMapping("/{id}")
    public CaseResponse get(@PathVariable Long id) {
        return caseService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public CaseResponse create(@Valid @RequestBody CaseRequest request) {
        return caseService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public CaseResponse update(@PathVariable Long id, @Valid @RequestBody CaseRequest request) {
        return caseService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public CaseResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        return caseService.updateStatus(id, request);
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE')")
    public CaseResponse assign(@PathVariable Long id, @RequestBody AssignLawyerRequest request) {
        return caseService.assignLawyer(id, request);
    }

    @GetMapping("/{id}/timeline")
    public PageResponse<TimelineResponse> timeline(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return caseService.timeline(id, page, size);
    }
}
