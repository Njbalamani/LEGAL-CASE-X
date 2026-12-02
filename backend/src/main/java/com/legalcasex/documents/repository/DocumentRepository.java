package com.legalcasex.documents.repository;

import com.legalcasex.common.enums.Enums.DocumentCategory;
import com.legalcasex.documents.entity.LegalDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DocumentRepository extends JpaRepository<LegalDocument, Long> {

    @Query("""
            select d from LegalDocument d
            where d.deleted = false
              and (:keyword is null or lower(d.originalName) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(d.description, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(d.legalCase.caseNumber, '')) like lower(concat('%', :keyword, '%')))
              and (:category is null or d.category = :category)
              and (:caseId is null or d.legalCase.id = :caseId)
              and (:clientId is null or d.client.id = :clientId or d.legalCase.client.id = :clientId)
              and (:excludePrivate = false or d.accessLevel <> :privateLevel)
            """)
    Page<LegalDocument> search(@Param("keyword") String keyword,
                               @Param("category") DocumentCategory category,
                               @Param("caseId") Long caseId,
                               @Param("clientId") Long clientId,
                               @Param("excludePrivate") boolean excludePrivate,
                               @Param("privateLevel") com.legalcasex.common.enums.Enums.DocumentAccessLevel privateLevel,
                               Pageable pageable);

    List<LegalDocument> findByLegalCaseIdAndDeletedFalse(Long caseId);
}
