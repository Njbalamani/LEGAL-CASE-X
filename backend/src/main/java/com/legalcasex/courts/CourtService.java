package com.legalcasex.courts;

import com.legalcasex.audit.AuditService;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.courts.dto.CourtDtos.CourtRequest;
import com.legalcasex.courts.dto.CourtDtos.CourtResponse;
import com.legalcasex.courts.entity.Court;
import com.legalcasex.courts.repository.CourtRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourtService {

    private final CourtRepository courtRepository;
    private final AuditService auditService;

    public CourtService(CourtRepository courtRepository, AuditService auditService) {
        this.courtRepository = courtRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CourtResponse> list(String keyword, String courtType, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("name").ascending());
        return PageResponse.from(courtRepository.search(blankToNull(keyword), blankToNull(courtType), pageable),
                CourtResponse::from);
    }

    @Transactional(readOnly = true)
    public List<CourtResponse> activeCourts() {
        return courtRepository.findByActiveTrueOrderByNameAsc().stream().map(CourtResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CourtResponse get(Long id) {
        return CourtResponse.from(require(id));
    }

    @Transactional
    public CourtResponse create(CourtRequest request) {
        Court court = new Court();
        apply(court, request);
        court.setCourtCode(nextCode());
        courtRepository.save(court);
        auditService.record("COURT_CREATED", "Court", court.getId(), "Created court " + court.getName());
        return CourtResponse.from(court);
    }

    @Transactional
    public CourtResponse update(Long id, CourtRequest request) {
        Court court = require(id);
        apply(court, request);
        courtRepository.save(court);
        auditService.record("COURT_UPDATED", "Court", court.getId(), "Updated court " + court.getName());
        return CourtResponse.from(court);
    }

    private Court require(Long id) {
        return courtRepository.findById(id).orElseThrow(() -> ApiException.notFound("Court not found"));
    }

    private void apply(Court court, CourtRequest request) {
        court.setName(request.name());
        court.setCourtType(request.courtType());
        court.setJurisdiction(request.jurisdiction());
        court.setAddress(request.address());
        court.setCity(request.city());
        court.setState(request.state());
        court.setContactNumber(request.contactNumber());
        court.setJudgeName(request.judgeName());
        court.setActive(request.active() == null || request.active());
    }

    private String nextCode() {
        long next = courtRepository.count() + 101;
        String code = "CRT-" + String.format("%04d", next);
        while (courtRepository.findByCourtCode(code).isPresent()) {
            next++;
            code = "CRT-" + String.format("%04d", next);
        }
        return code;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
