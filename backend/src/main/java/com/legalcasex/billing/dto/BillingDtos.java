package com.legalcasex.billing.dto;

import com.legalcasex.billing.entity.Expense;
import com.legalcasex.billing.entity.Invoice;
import com.legalcasex.billing.entity.InvoiceLineItem;
import com.legalcasex.common.enums.Enums.ExpenseCategory;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class BillingDtos {

    private BillingDtos() {
    }

    public record LineItemRequest(
            @NotBlank @Size(max = 300) String description,
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice
    ) {
    }

    public record InvoiceRequest(
            @NotNull Long clientId,
            Long caseId,
            LocalDate dueDate,
            @DecimalMin("0.00") BigDecimal taxRate,
            @Size(max = 2000) String notes,
            @NotEmpty List<LineItemRequest> lineItems
    ) {
    }

    public record LineItemResponse(Long id, String description, BigDecimal quantity,
                                   BigDecimal unitPrice, BigDecimal amount) {
        public static LineItemResponse from(InvoiceLineItem item) {
            return new LineItemResponse(item.getId(), item.getDescription(), item.getQuantity(),
                    item.getUnitPrice(), item.getAmount());
        }
    }

    public record InvoiceResponse(
            Long id, String invoiceNumber, Long clientId, String clientName,
            Long caseId, String caseNumber, LocalDate issuedDate, LocalDate dueDate,
            InvoiceStatus status, BigDecimal subtotal, BigDecimal taxRate, BigDecimal taxAmount,
            BigDecimal total, BigDecimal amountPaid, BigDecimal balance, String notes,
            List<LineItemResponse> lineItems, boolean overdue
    ) {
        public static InvoiceResponse from(Invoice i) {
            boolean overdue = i.getDueDate() != null && i.getDueDate().isBefore(LocalDate.now())
                    && i.getStatus() != InvoiceStatus.PAID && i.getStatus() != InvoiceStatus.VOID
                    && i.getStatus() != InvoiceStatus.DRAFT;
            return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getClient().getId(),
                    i.getClient().getName(),
                    i.getLegalCase() == null ? null : i.getLegalCase().getId(),
                    i.getLegalCase() == null ? null : i.getLegalCase().getCaseNumber(),
                    i.getIssuedDate(), i.getDueDate(), i.getStatus(), i.getSubtotal(), i.getTaxRate(),
                    i.getTaxAmount(), i.getTotal(), i.getAmountPaid(), i.getBalance(), i.getNotes(),
                    i.getLineItems().stream().map(LineItemResponse::from).toList(), overdue);
        }
    }

    public record MonthAmount(String month, BigDecimal amount) {
    }

    public record InvoiceSummary(
            BigDecimal totalInvoiced, BigDecimal totalPaid, BigDecimal outstanding,
            BigDecimal totalExpenses, long draftCount, long issuedCount, long partiallyPaidCount,
            long paidCount, long overdueCount, List<MonthAmount> monthlyInvoiced
    ) {
    }

    public record ExpenseRequest(
            Long caseId,
            @NotBlank @Size(max = 300) String description,
            @NotNull ExpenseCategory category,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            LocalDate incurredDate
    ) {
    }

    public record ExpenseResponse(Long id, Long caseId, String caseNumber, String description,
                                  ExpenseCategory category, BigDecimal amount, LocalDate incurredDate,
                                  String recordedByName) {
        public static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(e.getId(),
                    e.getLegalCase() == null ? null : e.getLegalCase().getId(),
                    e.getLegalCase() == null ? null : e.getLegalCase().getCaseNumber(),
                    e.getDescription(), e.getCategory(), e.getAmount(), e.getIncurredDate(),
                    e.getRecordedBy() == null ? null : e.getRecordedBy().getFullName());
        }
    }
}
