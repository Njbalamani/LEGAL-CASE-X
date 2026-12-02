package com.legalcasex.hearings.repository;

import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.hearings.entity.Hearing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface HearingRepository extends JpaRepository<Hearing, Long> {

    @Query("""
            select h from Hearing h
            where (:keyword is null or lower(h.purpose) like lower(concat('%', :keyword, '%'))
                   or lower(h.legalCase.caseNumber) like lower(concat('%', :keyword, '%'))
                   or lower(h.legalCase.title) like lower(concat('%', :keyword, '%')))
              and (:status is null or h.status = :status)
              and (:caseId is null or h.legalCase.id = :caseId)
              and (:lawyerId is null or h.legalCase.leadLawyer.id = :lawyerId)
              and (:clientId is null or h.legalCase.client.id = :clientId)
            """)
    Page<Hearing> search(@Param("keyword") String keyword,
                         @Param("status") HearingStatus status,
                         @Param("caseId") Long caseId,
                         @Param("lawyerId") Long lawyerId,
                         @Param("clientId") Long clientId,
                         Pageable pageable);

    @Query("""
            select h from Hearing h
            where h.hearingDate between :from and :to
              and (:lawyerId is null or h.legalCase.leadLawyer.id = :lawyerId)
              and (:clientId is null or h.legalCase.client.id = :clientId)
            order by h.hearingDate asc
            """)
    List<Hearing> calendar(@Param("from") LocalDateTime from,
                           @Param("to") LocalDateTime to,
                           @Param("lawyerId") Long lawyerId,
                           @Param("clientId") Long clientId);

    @Query("""
            select h from Hearing h
            where h.status = :status
              and h.hearingDate >= :from
              and (:lawyerId is null or h.legalCase.leadLawyer.id = :lawyerId)
              and (:clientId is null or h.legalCase.client.id = :clientId)
            order by h.hearingDate asc
            """)
    List<Hearing> upcoming(@Param("status") HearingStatus status,
                           @Param("from") LocalDateTime from,
                           @Param("lawyerId") Long lawyerId,
                           @Param("clientId") Long clientId,
                           Pageable pageable);

    List<Hearing> findByStatusAndHearingDateBetweenAndReminderSentFalse(HearingStatus status,
                                                                        LocalDateTime from,
                                                                        LocalDateTime to);

    List<Hearing> findByLegalCaseIdOrderByHearingDateDesc(Long caseId);

    Optional<Hearing> findFirstByLegalCaseIdAndStatusAndHearingDateAfterOrderByHearingDateAsc(
            Long caseId, HearingStatus status, LocalDateTime from);

    long countByStatus(HearingStatus status);

    long countByHearingDateBetween(LocalDateTime from, LocalDateTime to);

    long countByStatusAndHearingDateAfter(HearingStatus status, LocalDateTime from);
}
