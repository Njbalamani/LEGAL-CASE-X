package com.legalcasex.clients.repository;

import com.legalcasex.clients.entity.CommunicationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommunicationLogRepository extends JpaRepository<CommunicationLog, Long> {

    Page<CommunicationLog> findByClientIdOrderByOccurredAtDesc(Long clientId, Pageable pageable);
}
