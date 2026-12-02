package com.legalcasex.payments.dto;

import com.legalcasex.common.enums.Enums.PaymentMethod;
import com.legalcasex.common.enums.Enums.PaymentStatus;
import com.legalcasex.payments.entity.Payment;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record PaymentRequest(
            @NotNull Long invoiceId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull PaymentMethod method,
            @Size(max = 120) String transactionRef,
            @Size(max = 1000) String notes
    ) {
    }

    public record PaymentResponse(
            Long id, String paymentReference, Long invoiceId, String invoiceNumber,
            String clientName, BigDecimal amount, PaymentMethod method, PaymentStatus status,
            Instant paidAt, String transactionRef, String notes, String recordedByName
    ) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getPaymentReference(), p.getInvoice().getId(),
                    p.getInvoice().getInvoiceNumber(), p.getInvoice().getClient().getName(),
                    p.getAmount(), p.getMethod(), p.getStatus(), p.getPaidAt(), p.getTransactionRef(),
                    p.getNotes(), p.getRecordedBy() == null ? null : p.getRecordedBy().getFullName());
        }
    }
}
