package com.legalcasex.evidence.repository;

import com.legalcasex.evidence.entity.EvidenceCustodyLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvidenceCustodyLogRepository extends JpaRepository<EvidenceCustodyLog, Long> {

    Page<EvidenceCustodyLog> findByEvidenceIdOrderByOccurredAtDesc(Long evidenceId, Pageable pageable);
}
