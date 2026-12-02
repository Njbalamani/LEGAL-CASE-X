package com.legalcasex.billing;

import com.legalcasex.audit.AuditService;
import com.legalcasex.billing.dto.BillingDtos.ExpenseRequest;
import com.legalcasex.billing.dto.BillingDtos.ExpenseResponse;
import com.legalcasex.billing.dto.BillingDtos.InvoiceRequest;
import com.legalcasex.billing.dto.BillingDtos.InvoiceResponse;
import com.legalcasex.billing.dto.BillingDtos.InvoiceSummary;
import com.legalcasex.billing.dto.BillingDtos.LineItemRequest;
import com.legalcasex.billing.dto.BillingDtos.MonthAmount;
import com.legalcasex.billing.entity.Expense;
import com.legalcasex.billing.entity.Invoice;
import com.legalcasex.billing.entity.InvoiceLineItem;
import com.legalcasex.billing.repository.ExpenseRepository;
import com.legalcasex.billing.repository.InvoiceRepository;
import com.legalcasex.cases.CaseService;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

@Service
public class InvoiceService {

    private static final EnumSet<InvoiceStatus> OUTSTANDING_EXCLUDED =
            EnumSet.of(InvoiceStatus.PAID, InvoiceStatus.VOID, InvoiceStatus.DRAFT);

    private final InvoiceRepository invoiceRepository;
    private final ExpenseRepository expenseRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final AuditService auditService;
    private final com.legalcasex.notifications.NotificationService notificationService;

    public InvoiceService(InvoiceRepository invoiceRepository,
                          ExpenseRepository expenseRepository,
                          ClientRepository clientRepository,
                          UserRepository userRepository,
                          CaseService caseService,
                          AuditService auditService,
                          com.legalcasex.notifications.NotificationService notificationService) {
        this.invoiceRepository = invoiceRepository;
        this.expenseRepository = expenseRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> list(String keyword, InvoiceStatus status, Long clientId,
                                              Long caseId, int page, int size) {
        Long effectiveClientId = SecurityUtils.isClient() ? currentClient().getId() : clientId;
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(invoiceRepository.search(blankToNull(keyword), status, effectiveClientId,
                caseId, pageable), InvoiceResponse::from);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(Long id) {
        return InvoiceResponse.from(requireAccessible(id));
    }

    @Transactional
    public InvoiceResponse create(InvoiceRequest request) {
        requireFinance();
        Client client = clientRepository.findById(request.clientId())
                .orElseThrow(() -> ApiException.notFound("Client not found"));
        LegalCase legalCase = request.caseId() == null ? null : caseService.requireAccessible(request.caseId());
        if (legalCase != null && !Objects.equals(legalCase.getClient().getId(), client.getId())) {
            throw ApiException.badRequest("Invoice client does not match the selected case");
        }
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(nextInvoiceNumber());
        invoice.setClient(client);
        invoice.setLegalCase(legalCase);
        invoice.setDueDate(request.dueDate());
        invoice.setTaxRate(request.taxRate() == null ? BigDecimal.ZERO : request.taxRate());
        invoice.setNotes(request.notes());
        invoice.setCreatedBy(currentUser());
        applyLineItems(invoice, request.lineItems());
        invoiceRepository.save(invoice);
        auditService.record("INVOICE_CREATED", "Invoice", invoice.getId(),
                "Created invoice " + invoice.getInvoiceNumber());
        return InvoiceResponse.from(invoice);
    }

    @Transactional
    public InvoiceResponse update(Long id, InvoiceRequest request) {
        requireFinance();
        Invoice invoice = requireAccessible(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw ApiException.badRequest("Only draft invoices can be edited");
        }
        Client client = clientRepository.findById(request.clientId())
                .orElseThrow(() -> ApiException.notFound("Client not found"));
        LegalCase legalCase = request.caseId() == null ? null : caseService.requireAccessible(request.caseId());
        if (legalCase != null && !Objects.equals(legalCase.getClient().getId(), client.getId())) {
            throw ApiException.badRequest("Invoice client does not match the selected case");
        }
        invoice.setClient(client);
        invoice.setLegalCase(legalCase);
        invoice.setDueDate(request.dueDate());
        invoice.setTaxRate(request.taxRate() == null ? BigDecimal.ZERO : request.taxRate());
        invoice.setNotes(request.notes());
        invoice.getLineItems().clear();
        applyLineItems(invoice, request.lineItems());
        invoiceRepository.save(invoice);
        auditService.record("INVOICE_UPDATED", "Invoice", invoice.getId(),
                "Updated invoice " + invoice.getInvoiceNumber());
        return InvoiceResponse.from(invoice);
    }

    @Transactional
    public InvoiceResponse issue(Long id) {
        requireFinance();
        Invoice invoice = requireAccessible(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw ApiException.badRequest("Only draft invoices can be issued");
        }
        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setIssuedDate(LocalDate.now());
        if (invoice.getDueDate() == null) {
            invoice.setDueDate(LocalDate.now().plusDays(15));
        }
        invoiceRepository.save(invoice);
        if (invoice.getLegalCase() != null) {
            caseService.addTimeline(invoice.getLegalCase(), "INVOICE_ISSUED",
                    "Invoice issued: " + invoice.getInvoiceNumber());
        }
        auditService.record("INVOICE_ISSUED", "Invoice", invoice.getId(),
                "Issued invoice " + invoice.getInvoiceNumber());
        if (invoice.getClient().getUser() != null) {
            notificationService.notifyUser(invoice.getClient().getUser().getId(),
                    "Invoice issued", "Invoice " + invoice.getInvoiceNumber() + " for "
                            + invoice.getTotal() + " is due " + invoice.getDueDate(),
                    com.legalcasex.common.enums.Enums.NotificationType.INVOICE, "/billing");
        }
        return InvoiceResponse.from(invoice);
    }

    @Transactional
    public InvoiceResponse voidInvoice(Long id) {
        requireFinance();
        Invoice invoice = requireAccessible(id);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw ApiException.badRequest("Paid invoices cannot be voided");
        }
        invoice.setStatus(InvoiceStatus.VOID);
        invoiceRepository.save(invoice);
        auditService.record("INVOICE_VOIDED", "Invoice", invoice.getId(),
                "Voided invoice " + invoice.getInvoiceNumber());
        return InvoiceResponse.from(invoice);
    }

    @Transactional
    public int markOverdue() {
        var candidates = invoiceRepository.findByStatusInAndDueDateBefore(
                List.of(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID), LocalDate.now());
        int count = 0;
        for (Invoice invoice : candidates) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
            invoiceRepository.save(invoice);
            count++;
        }
        return count;
    }

    @Transactional(readOnly = true)
    public InvoiceSummary summary() {
        BigDecimal totalInvoiced = invoiceRepository.sumTotalInvoiced(InvoiceStatus.VOID);
        BigDecimal totalPaid = invoiceRepository.sumTotalPaid(InvoiceStatus.VOID);
        BigDecimal outstanding = invoiceRepository.sumOutstanding(OUTSTANDING_EXCLUDED);
        BigDecimal expenses = expenseRepository.sumAll();
        LocalDate from = LocalDate.now().minusMonths(11).withDayOfMonth(1);
        List<MonthAmount> monthly = new ArrayList<>();
        for (Object[] row : invoiceRepository.monthlyInvoiced(from, InvoiceStatus.VOID)) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            monthly.add(new MonthAmount(YearMonth.of(year, month).toString(),
                    (BigDecimal) row[2]));
        }
        return new InvoiceSummary(totalInvoiced, totalPaid, outstanding, expenses,
                invoiceRepository.countByStatus(InvoiceStatus.DRAFT),
                invoiceRepository.countByStatus(InvoiceStatus.ISSUED),
                invoiceRepository.countByStatus(InvoiceStatus.PARTIALLY_PAID),
                invoiceRepository.countByStatus(InvoiceStatus.PAID),
                invoiceRepository.countByStatus(InvoiceStatus.OVERDUE), monthly);
    }

    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> expenses(String keyword, Long caseId, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "incurredDate"));
        return PageResponse.from(expenseRepository.search(blankToNull(keyword), caseId, pageable),
                ExpenseResponse::from);
    }

    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request) {
        requireFinance();
        LegalCase legalCase = request.caseId() == null ? null : caseService.requireAccessible(request.caseId());
        Expense expense = new Expense();
        expense.setLegalCase(legalCase);
        expense.setDescription(request.description());
        expense.setCategory(request.category());
        expense.setAmount(request.amount());
        expense.setIncurredDate(request.incurredDate() == null ? LocalDate.now() : request.incurredDate());
        expense.setRecordedBy(currentUser());
        expenseRepository.save(expense);
        auditService.record("EXPENSE_RECORDED", "Expense", expense.getId(),
                "Recorded expense " + expense.getDescription());
        return ExpenseResponse.from(expense);
    }

    @Transactional(readOnly = true)
    public Invoice requireAccessible(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Invoice not found"));
        if (SecurityUtils.isClient()) {
            Client own = currentClient();
            boolean owns = Objects.equals(invoice.getClient().getId(), own.getId())
                    || (invoice.getLegalCase() != null
                    && Objects.equals(invoice.getLegalCase().getClient().getId(), own.getId()));
            if (!owns) {
                throw ApiException.forbidden("You can only access your own invoices");
            }
        }
        return invoice;
    }

    private void applyLineItems(Invoice invoice, List<LineItemRequest> items) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (LineItemRequest request : items) {
            InvoiceLineItem item = new InvoiceLineItem();
            item.setDescription(request.description());
            item.setQuantity(request.quantity());
            item.setUnitPrice(request.unitPrice());
            BigDecimal amount = request.quantity().multiply(request.unitPrice()).setScale(2, RoundingMode.HALF_UP);
            item.setAmount(amount);
            subtotal = subtotal.add(amount);
            invoice.addLineItem(item);
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(invoice.getTaxRate())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);
        invoice.setSubtotal(subtotal);
        invoice.setTaxAmount(tax);
        invoice.setTotal(total);
        invoice.setAmountPaid(BigDecimal.ZERO);
        invoice.setBalance(total);
    }

    private String nextInvoiceNumber() {
        int year = Year.now().getValue();
        long next = invoiceRepository.count() + 1001;
        String number = "INV-" + year + "-" + String.format("%05d", next);
        while (invoiceRepository.existsByInvoiceNumber(number)) {
            next++;
            number = "INV-" + year + "-" + String.format("%05d", next);
        }
        return number;
    }

    private Client currentClient() {
        return clientRepository.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("No client profile is linked to this account"));
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private void requireFinance() {
        if (!SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN, Role.FINANCE_OFFICER)) {
            throw ApiException.forbidden("Only finance officers and administrators can manage billing");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
