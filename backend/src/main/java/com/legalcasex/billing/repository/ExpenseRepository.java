package com.legalcasex.billing.repository;

import com.legalcasex.billing.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findByLegalCaseIdOrderByIncurredDateDesc(Long caseId, Pageable pageable);

    @Query("select coalesce(sum(e.amount), 0) from Expense e")
    BigDecimal sumAll();

    @Query("""
            select e from Expense e
            where (:keyword is null or lower(e.description) like lower(concat('%', :keyword, '%')))
              and (:caseId is null or e.legalCase.id = :caseId)
            """)
    Page<Expense> search(@Param("keyword") String keyword, @Param("caseId") Long caseId, Pageable pageable);
}
