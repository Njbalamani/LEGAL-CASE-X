package com.legalcasex.cases.repository;

import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.common.enums.Enums.CaseCategory;
import com.legalcasex.common.enums.Enums.CaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CaseRepository extends JpaRepository<LegalCase, Long>, JpaSpecificationExecutor<LegalCase> {

    Optional<LegalCase> findByCaseNumber(String caseNumber);

    boolean existsByCaseNumber(String caseNumber);

    long countByStatus(CaseStatus status);

    long countByStatusIn(Collection<CaseStatus> statuses);

    long countByClientId(Long clientId);

    long countByClientIdAndStatusNotIn(Long clientId, Collection<CaseStatus> statuses);

    long countByLeadLawyerIdAndStatusNotIn(Long lawyerId, Collection<CaseStatus> statuses);

    List<LegalCase> findByClientIdOrderByCreatedAtDesc(Long clientId);

    List<LegalCase> findByLeadLawyerIdAndStatusNotInOrderByPriorityAsc(Long lawyerId,
                                                                       Collection<CaseStatus> statuses);

    @Query("""
            select c from LegalCase c
            where (:keyword is null or lower(c.title) like lower(concat('%', :keyword, '%'))
                   or lower(c.caseNumber) like lower(concat('%', :keyword, '%'))
                   or lower(c.client.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or c.status = :status)
              and (:category is null or c.category = :category)
              and (:clientId is null or c.client.id = :clientId)
              and (:lawyerId is null or c.leadLawyer.id = :lawyerId)
              and (:courtId is null or c.court.id = :courtId)
            """)
    Page<LegalCase> search(@Param("keyword") String keyword,
                           @Param("status") CaseStatus status,
                           @Param("category") CaseCategory category,
                           @Param("clientId") Long clientId,
                           @Param("lawyerId") Long lawyerId,
                           @Param("courtId") Long courtId,
                           Pageable pageable);

    @Query("select c.category, count(c) from LegalCase c group by c.category order by count(c) desc")
    List<Object[]> countByCategory();

    @Query("select c.status, count(c) from LegalCase c group by c.status order by count(c) desc")
    List<Object[]> countByStatusGrouped();

    @Query("""
            select year(c.filingDate), month(c.filingDate), count(c)
            from LegalCase c
            where c.filingDate >= :from
            group by year(c.filingDate), month(c.filingDate)
            order by year(c.filingDate), month(c.filingDate)
            """)
    List<Object[]> monthlyRegistrations(@Param("from") LocalDate from);

    @Query("""
            select l.id, l.user.fullName, count(c)
            from Lawyer l left join LegalCase c on c.leadLawyer = l and c.status not in :closedStatuses
            group by l.id, l.user.fullName
            order by count(c) desc
            """)
    List<Object[]> lawyerWorkload(@Param("closedStatuses") Collection<CaseStatus> closedStatuses);
}
