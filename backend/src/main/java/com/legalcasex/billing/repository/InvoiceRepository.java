package com.legalcasex.billing.repository;

import com.legalcasex.billing.entity.Invoice;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    boolean existsByInvoiceNumber(String invoiceNumber);

    long countByStatus(InvoiceStatus status);

    List<Invoice> findByStatusInAndDueDateBefore(Collection<InvoiceStatus> statuses, LocalDate date);

    @Query("""
            select i from Invoice i
            where (:keyword is null or lower(i.invoiceNumber) like lower(concat('%', :keyword, '%'))
                   or lower(i.client.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or i.status = :status)
              and (:clientId is null or i.client.id = :clientId)
              and (:caseId is null or i.legalCase.id = :caseId)
            """)
    Page<Invoice> search(@Param("keyword") String keyword,
                         @Param("status") InvoiceStatus status,
                         @Param("clientId") Long clientId,
                         @Param("caseId") Long caseId,
                         Pageable pageable);

    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status <> :voidStatus")
    BigDecimal sumTotalInvoiced(@Param("voidStatus") InvoiceStatus voidStatus);

    @Query("select coalesce(sum(i.amountPaid), 0) from Invoice i where i.status <> :voidStatus")
    BigDecimal sumTotalPaid(@Param("voidStatus") InvoiceStatus voidStatus);

    @Query("select coalesce(sum(i.balance), 0) from Invoice i where i.status not in :excluded")
    BigDecimal sumOutstanding(@Param("excluded") Collection<InvoiceStatus> excluded);

    @Query("""
            select year(i.issuedDate), month(i.issuedDate), coalesce(sum(i.total), 0)
            from Invoice i
            where i.issuedDate >= :from and i.status <> :voidStatus
            group by year(i.issuedDate), month(i.issuedDate)
            order by year(i.issuedDate), month(i.issuedDate)
            """)
    List<Object[]> monthlyInvoiced(@Param("from") LocalDate from,
                                   @Param("voidStatus") InvoiceStatus voidStatus);
}
