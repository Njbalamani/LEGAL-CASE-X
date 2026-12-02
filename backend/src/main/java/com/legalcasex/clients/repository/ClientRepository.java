package com.legalcasex.clients.repository;

import com.legalcasex.clients.entity.Client;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.ClientType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByUserId(Long userId);

    Optional<Client> findByClientCode(String clientCode);

    boolean existsByEmailIgnoreCase(String email);

    long countByStatus(ClientStatus status);

    @Query("""
            select c from Client c
            where (:keyword is null or lower(c.name) like lower(concat('%', :keyword, '%'))
                   or lower(c.email) like lower(concat('%', :keyword, '%'))
                   or lower(c.clientCode) like lower(concat('%', :keyword, '%')))
              and (:type is null or c.type = :type)
              and (:status is null or c.status = :status)
            """)
    Page<Client> search(@Param("keyword") String keyword,
                        @Param("type") ClientType type,
                        @Param("status") ClientStatus status,
                        Pageable pageable);
}
