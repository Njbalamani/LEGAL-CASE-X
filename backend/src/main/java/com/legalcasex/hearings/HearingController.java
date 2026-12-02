package com.legalcasex.hearings;

import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.hearings.dto.HearingDtos.HearingOutcomeRequest;
import com.legalcasex.hearings.dto.HearingDtos.HearingRequest;
import com.legalcasex.hearings.dto.HearingDtos.HearingResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/hearings")
public class HearingController {

    private final HearingService hearingService;

    public HearingController(HearingService hearingService) {
        this.hearingService = hearingService;
    }

    @GetMapping
    public PageResponse<HearingResponse> list(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) HearingStatus status,
                                              @RequestParam(required = false) Long caseId,
                                              @RequestParam(required = false) Long lawyerId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return hearingService.list(keyword, status, caseId, lawyerId, page, size);
    }

    @GetMapping("/calendar")
    public List<HearingResponse> calendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long lawyerId) {
        return hearingService.calendar(from, to, lawyerId);
    }

    @GetMapping("/upcoming")
    public List<HearingResponse> upcoming(@RequestParam(defaultValue = "5") int limit) {
        return hearingService.upcoming(limit);
    }

    @GetMapping("/{id}")
    public HearingResponse get(@PathVariable Long id) {
        return hearingService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public HearingResponse create(@Valid @RequestBody HearingRequest request) {
        return hearingService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public HearingResponse update(@PathVariable Long id, @Valid @RequestBody HearingRequest request) {
        return hearingService.update(id, request);
    }

    @PatchMapping("/{id}/outcome")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public HearingResponse outcome(@PathVariable Long id,
                                   @Valid @RequestBody HearingOutcomeRequest request) {
        return hearingService.recordOutcome(id, request);
    }
}
