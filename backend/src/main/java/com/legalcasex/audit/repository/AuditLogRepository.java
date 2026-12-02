package com.legalcasex.audit.repository;

import com.legalcasex.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            select a from AuditLog a
            where (:keyword is null or lower(a.action) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(a.userEmail, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(a.entityType, '')) like lower(concat('%', :keyword, '%')))
              and (:action is null or a.action = :action)
            """)
    Page<AuditLog> search(@Param("keyword") String keyword,
                          @Param("action") String action,
                          Pageable pageable);

    Page<AuditLog> findByUserIdOrderByOccurredAtDesc(Long userId, Pageable pageable);
}
