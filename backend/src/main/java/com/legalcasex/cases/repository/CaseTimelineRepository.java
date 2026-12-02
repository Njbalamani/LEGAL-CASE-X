package com.legalcasex.cases.repository;

import com.legalcasex.cases.entity.CaseTimeline;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseTimelineRepository extends JpaRepository<CaseTimeline, Long> {

    Page<CaseTimeline> findByLegalCaseIdOrderByOccurredAtDesc(Long caseId, Pageable pageable);
}
