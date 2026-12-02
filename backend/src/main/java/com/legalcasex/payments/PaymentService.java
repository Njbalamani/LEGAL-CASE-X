package com.legalcasex.payments;

import com.legalcasex.audit.AuditService;
import com.legalcasex.billing.InvoiceService;
import com.legalcasex.billing.entity.Invoice;
import com.legalcasex.billing.repository.InvoiceRepository;
import com.legalcasex.cases.CaseService;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import com.legalcasex.common.enums.Enums.PaymentStatus;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.payments.dto.PaymentDtos.PaymentRequest;
import com.legalcasex.payments.dto.PaymentDtos.PaymentResponse;
import com.legalcasex.payments.entity.Payment;
import com.legalcasex.payments.repository.PaymentRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Year;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final AuditService auditService;
    private final com.legalcasex.notifications.NotificationService notificationService;

    public PaymentService(PaymentRepository paymentRepository,
                          InvoiceRepository invoiceRepository,
                          InvoiceService invoiceService,
                          UserRepository userRepository,
                          CaseService caseService,
                          AuditService auditService,
                          com.legalcasex.notifications.NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> list(String keyword, PaymentStatus status, int page, int size) {
        requireFinance();
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "paidAt"));
        return PageResponse.from(paymentRepository.search(blankToNull(keyword), status, pageable),
                PaymentResponse::from);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> byInvoice(Long invoiceId) {
        invoiceService.requireAccessible(invoiceId);
        return paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId).stream()
                .map(PaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(Long id) {
        requireFinance();
        return PaymentResponse.from(require(id));
    }

    @Transactional
    public PaymentResponse record(PaymentRequest request) {
        requireFinance();
        Invoice invoice = invoiceService.requireAccessible(request.invoiceId());
        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            throw ApiException.badRequest("Issue the invoice before recording a payment");
        }
        if (invoice.getStatus() == InvoiceStatus.VOID) {
            throw ApiException.badRequest("Void invoices cannot receive payments");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw ApiException.badRequest("This invoice is already fully paid");
        }
        if (request.amount().compareTo(invoice.getBalance()) > 0) {
            throw ApiException.badRequest("Payment exceeds the outstanding balance of " + invoice.getBalance());
        }
        Payment payment = new Payment();
        payment.setPaymentReference(nextReference());
        payment.setInvoice(invoice);
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setPaidAt(Instant.now());
        payment.setTransactionRef(request.transactionRef());
        payment.setNotes(request.notes() == null ? "Simulated payment - no external gateway configured"
                : request.notes());
        payment.setRecordedBy(currentUser());
        paymentRepository.save(payment);

        BigDecimal paid = invoice.getAmountPaid().add(request.amount());
        BigDecimal balance = invoice.getTotal().subtract(paid);
        invoice.setAmountPaid(paid);
        invoice.setBalance(balance);
        invoice.setStatus(balance.compareTo(BigDecimal.ZERO) <= 0
                ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID);
        invoiceRepository.save(invoice);
        if (invoice.getLegalCase() != null) {
            caseService.addTimeline(invoice.getLegalCase(), "PAYMENT_RECEIVED",
                    "Payment received: " + request.amount());
        }
        auditService.record("PAYMENT_RECORDED", "Payment", payment.getId(),
                "Payment " + payment.getPaymentReference() + " for " + invoice.getInvoiceNumber());
        if (invoice.getClient().getUser() != null) {
            notificationService.notifyUser(invoice.getClient().getUser().getId(),
                    "Payment recorded", "Payment of " + request.amount() + " received for invoice "
                            + invoice.getInvoiceNumber(),
                    com.legalcasex.common.enums.Enums.NotificationType.INVOICE, "/billing");
        }
        return PaymentResponse.from(payment);
    }

    private Payment require(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Payment not found"));
    }

    private String nextReference() {
        int year = Year.now().getValue();
        long next = paymentRepository.count() + 1001;
        String reference = "PAY-" + year + "-" + String.format("%05d", next);
        while (paymentRepository.findByPaymentReference(reference).isPresent()) {
            next++;
            reference = "PAY-" + year + "-" + String.format("%05d", next);
        }
        return reference;
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private void requireFinance() {
        if (!SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN, Role.FINANCE_OFFICER)) {
            throw ApiException.forbidden("Only finance officers and administrators can access payments");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
