package com.legalcasex.billing;

import com.legalcasex.billing.dto.BillingDtos.ExpenseRequest;
import com.legalcasex.billing.dto.BillingDtos.ExpenseResponse;
import com.legalcasex.billing.dto.BillingDtos.InvoiceRequest;
import com.legalcasex.billing.dto.BillingDtos.InvoiceResponse;
import com.legalcasex.billing.dto.BillingDtos.InvoiceSummary;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    public PageResponse<InvoiceResponse> list(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) InvoiceStatus status,
                                              @RequestParam(required = false) Long clientId,
                                              @RequestParam(required = false) Long caseId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return invoiceService.list(keyword, status, clientId, caseId, page, size);
    }

    @GetMapping("/summary")
    public InvoiceSummary summary() {
        return invoiceService.summary();
    }

    @GetMapping("/{id}")
    public InvoiceResponse get(@PathVariable Long id) {
        return invoiceService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<InvoiceResponse> create(@Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public InvoiceResponse update(@PathVariable Long id, @Valid @RequestBody InvoiceRequest request) {
        return invoiceService.update(id, request);
    }

    @PatchMapping("/{id}/issue")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public InvoiceResponse issue(@PathVariable Long id) {
        return invoiceService.issue(id);
    }

    @PatchMapping("/{id}/void")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public InvoiceResponse voidInvoice(@PathVariable Long id) {
        return invoiceService.voidInvoice(id);
    }

    @GetMapping("/expenses")
    public PageResponse<ExpenseResponse> expenses(@RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) Long caseId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return invoiceService.expenses(keyword, caseId, page, size);
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<ExpenseResponse> createExpense(@Valid @RequestBody ExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.createExpense(request));
    }
}
