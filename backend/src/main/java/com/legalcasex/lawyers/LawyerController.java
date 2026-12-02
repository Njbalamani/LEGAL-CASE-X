package com.legalcasex.lawyers;

import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.lawyers.dto.LawyerDtos.AvailabilityRequest;
import com.legalcasex.lawyers.dto.LawyerDtos.LawyerRequest;
import com.legalcasex.lawyers.dto.LawyerDtos.LawyerResponse;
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
@RequestMapping("/api/lawyers")
public class LawyerController {

    private final LawyerService lawyerService;

    public LawyerController(LawyerService lawyerService) {
        this.lawyerService = lawyerService;
    }

    @GetMapping
    public PageResponse<LawyerResponse> list(@RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String specialization,
                                             @RequestParam(required = false) AvailabilityStatus availability,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return lawyerService.list(keyword, specialization, availability, page, size);
    }

    @GetMapping("/workload")
    public List<LawyerResponse> workload() {
        return lawyerService.workload();
    }

    @GetMapping("/me")
    public LawyerResponse mine() {
        return lawyerService.mine();
    }

    @GetMapping("/{id}")
    public LawyerResponse get(@PathVariable Long id) {
        return lawyerService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN')")
    public LawyerResponse create(@Valid @RequestBody LawyerRequest request) {
        return lawyerService.create(request);
    }

    @PutMapping("/{id}")
    public LawyerResponse update(@PathVariable Long id, @Valid @RequestBody LawyerRequest request) {
        return lawyerService.update(id, request);
    }

    @PatchMapping("/{id}/availability")
    public LawyerResponse availability(@PathVariable Long id, @RequestBody AvailabilityRequest request) {
        return lawyerService.updateAvailability(id, request);
    }
}
