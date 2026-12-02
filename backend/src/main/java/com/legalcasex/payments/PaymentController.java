package com.legalcasex.payments;

import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.PaymentStatus;
import com.legalcasex.payments.dto.PaymentDtos.PaymentRequest;
import com.legalcasex.payments.dto.PaymentDtos.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public PageResponse<PaymentResponse> list(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) PaymentStatus status,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return paymentService.list(keyword, status, page, size);
    }

    @GetMapping("/invoice/{invoiceId}")
    public List<PaymentResponse> byInvoice(@PathVariable Long invoiceId) {
        return paymentService.byInvoice(invoiceId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public PaymentResponse get(@PathVariable Long id) {
        return paymentService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<PaymentResponse> record(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.record(request));
    }
}
