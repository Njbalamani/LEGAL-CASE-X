package com.legalcasex.audit.repository;

import com.legalcasex.audit.entity.LoginHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {

    Page<LoginHistory> findByEmailIgnoreCaseOrderByOccurredAtDesc(String email, Pageable pageable);

    Page<LoginHistory> findAllByOrderByOccurredAtDesc(Pageable pageable);
}
