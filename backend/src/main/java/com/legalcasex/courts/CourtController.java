package com.legalcasex.courts;

import com.legalcasex.common.PageResponse;
import com.legalcasex.courts.dto.CourtDtos.CourtRequest;
import com.legalcasex.courts.dto.CourtDtos.CourtResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/courts")
public class CourtController {

    private final CourtService courtService;

    public CourtController(CourtService courtService) {
        this.courtService = courtService;
    }

    @GetMapping
    public PageResponse<CourtResponse> list(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String courtType,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return courtService.list(keyword, courtType, page, size);
    }

    @GetMapping("/active")
    public List<CourtResponse> active() {
        return courtService.activeCourts();
    }

    @GetMapping("/{id}")
    public CourtResponse get(@PathVariable Long id) {
        return courtService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN')")
    public CourtResponse create(@Valid @RequestBody CourtRequest request) {
        return courtService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN')")
    public CourtResponse update(@PathVariable Long id, @Valid @RequestBody CourtRequest request) {
        return courtService.update(id, request);
    }
}
