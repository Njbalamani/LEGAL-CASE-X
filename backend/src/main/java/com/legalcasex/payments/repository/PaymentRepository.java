package com.legalcasex.payments.repository;

import com.legalcasex.common.enums.Enums.PaymentStatus;
import com.legalcasex.payments.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentReference(String paymentReference);

    List<Payment> findByInvoiceIdOrderByPaidAtDesc(Long invoiceId);

    @Query("""
            select p from Payment p
            where (:keyword is null or lower(p.paymentReference) like lower(concat('%', :keyword, '%'))
                   or lower(p.invoice.invoiceNumber) like lower(concat('%', :keyword, '%')))
              and (:status is null or p.status = :status)
            """)
    Page<Payment> search(@Param("keyword") String keyword,
                         @Param("status") PaymentStatus status,
                         Pageable pageable);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = :status")
    BigDecimal sumByStatus(@Param("status") PaymentStatus status);

}
