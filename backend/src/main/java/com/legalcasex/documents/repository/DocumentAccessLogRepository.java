package com.legalcasex.documents.repository;

import com.legalcasex.documents.entity.DocumentAccessLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentAccessLogRepository extends JpaRepository<DocumentAccessLog, Long> {

    Page<DocumentAccessLog> findByDocumentIdOrderByOccurredAtDesc(Long documentId, Pageable pageable);
}
