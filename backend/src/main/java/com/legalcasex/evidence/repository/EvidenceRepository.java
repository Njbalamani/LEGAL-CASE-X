package com.legalcasex.evidence.repository;

import com.legalcasex.common.enums.Enums.EvidenceCategory;
import com.legalcasex.common.enums.Enums.EvidenceStatus;
import com.legalcasex.evidence.entity.Evidence;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {

    Optional<Evidence> findByEvidenceCode(String evidenceCode);

    List<Evidence> findByLegalCaseIdOrderByCreatedAtDesc(Long caseId);

    @Query("""
            select e from Evidence e
            where (:keyword is null or lower(e.title) like lower(concat('%', :keyword, '%'))
                   or lower(e.evidenceCode) like lower(concat('%', :keyword, '%'))
                   or lower(e.legalCase.caseNumber) like lower(concat('%', :keyword, '%')))
              and (:category is null or e.category = :category)
              and (:status is null or e.status = :status)
              and (:caseId is null or e.legalCase.id = :caseId)
            """)
    Page<Evidence> search(@Param("keyword") String keyword,
                          @Param("category") EvidenceCategory category,
                          @Param("status") EvidenceStatus status,
                          @Param("caseId") Long caseId,
                          Pageable pageable);
}
