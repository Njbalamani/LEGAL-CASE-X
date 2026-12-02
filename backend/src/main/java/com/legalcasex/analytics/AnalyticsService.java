package com.legalcasex.analytics;

import com.legalcasex.analytics.dto.AnalyticsDtos.Dashboard;
import com.legalcasex.analytics.dto.AnalyticsDtos.FinancialSummary;
import com.legalcasex.analytics.dto.AnalyticsDtos.LawyerWorkload;
import com.legalcasex.analytics.dto.AnalyticsDtos.MonthAmount;
import com.legalcasex.analytics.dto.AnalyticsDtos.MonthCount;
import com.legalcasex.analytics.dto.AnalyticsDtos.NameCount;
import com.legalcasex.billing.repository.ExpenseRepository;
import com.legalcasex.billing.repository.InvoiceRepository;
import com.legalcasex.cases.repository.CaseRepository;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import com.legalcasex.common.enums.Enums.PaymentStatus;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.hearings.repository.HearingRepository;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.payments.entity.Payment;
import com.legalcasex.payments.repository.PaymentRepository;
import com.legalcasex.tasks.repository.TaskRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private static final EnumSet<CaseStatus> CLOSED_CASES = EnumSet.of(CaseStatus.CLOSED);
    private static final EnumSet<CaseStatus> ACTIVE_CASES = EnumSet.complementOf(EnumSet.of(
            CaseStatus.CLOSED, CaseStatus.JUDGMENT));
    private static final EnumSet<TaskStatus> OPEN_TASKS =
            EnumSet.of(TaskStatus.TODO, TaskStatus.IN_PROGRESS, TaskStatus.BLOCKED);
    private static final EnumSet<InvoiceStatus> OUTSTANDING_EXCLUDED =
            EnumSet.of(InvoiceStatus.PAID, InvoiceStatus.VOID, InvoiceStatus.DRAFT);
    private static final EnumSet<InvoiceStatus> UNPAID =
            EnumSet.of(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE);

    private final CaseRepository caseRepository;
    private final ClientRepository clientRepository;
    private final LawyerRepository lawyerRepository;
    private final HearingRepository hearingRepository;
    private final TaskRepository taskRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;

    public AnalyticsService(CaseRepository caseRepository,
                            ClientRepository clientRepository,
                            LawyerRepository lawyerRepository,
                            HearingRepository hearingRepository,
                            TaskRepository taskRepository,
                            InvoiceRepository invoiceRepository,
                            PaymentRepository paymentRepository,
                            ExpenseRepository expenseRepository) {
        this.caseRepository = caseRepository;
        this.clientRepository = clientRepository;
        this.lawyerRepository = lawyerRepository;
        this.hearingRepository = hearingRepository;
        this.taskRepository = taskRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "analyticsDashboard", key = "'dashboard'")
    public Dashboard dashboard() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
        List<NameCount> categories = new ArrayList<>();
        for (Object[] row : caseRepository.countByCategory()) {
            categories.add(new NameCount(String.valueOf(row[0]), ((Number) row[1]).longValue()));
        }
        List<NameCount> statuses = new ArrayList<>();
        for (Object[] row : caseRepository.countByStatusGrouped()) {
            statuses.add(new NameCount(String.valueOf(row[0]), ((Number) row[1]).longValue()));
        }
        List<Lawyer> lawyers = lawyerRepository.findAll();
        long available = lawyers.stream().filter(l -> l.getAvailability() == AvailabilityStatus.AVAILABLE)
                .count();
        BigDecimal revenue = paymentRepository.sumByStatus(PaymentStatus.COMPLETED);
        BigDecimal outstanding = invoiceRepository.sumOutstanding(OUTSTANDING_EXCLUDED);
        long unpaidInvoices = unpaidCount();
        return new Dashboard(
                caseRepository.count(),
                caseRepository.countByStatusIn(ACTIVE_CASES),
                caseRepository.countByStatusIn(CLOSED_CASES),
                hearingRepository.countByStatusAndHearingDateAfter(HearingStatus.SCHEDULED, now),
                hearingRepository.countByHearingDateBetween(startOfDay, endOfDay),
                clientRepository.count(),
                clientRepository.countByStatus(ClientStatus.ACTIVE),
                lawyers.size(),
                available,
                taskRepository.countByStatusIn(OPEN_TASKS),
                taskRepository.countByDueDateBeforeAndStatusNotIn(now,
                        EnumSet.of(TaskStatus.DONE, TaskStatus.CANCELLED)),
                invoiceRepository.count(),
                unpaidInvoices,
                revenue,
                outstanding,
                expenseRepository.sumAll(),
                categories,
                statuses,
                monthlyRegistrations(),
                lawyerWorkload(),
                monthlyRevenue());
    }

    @Transactional(readOnly = true)
    public List<NameCount> caseCategories() {
        return dashboard().caseCategories();
    }

    @Transactional(readOnly = true)
    public List<MonthCount> monthlyRegistrations() {
        LocalDate from = LocalDate.now().minusMonths(11).withDayOfMonth(1);
        Map<YearMonth, Long> counts = new HashMap<>();
        for (Object[] row : caseRepository.monthlyRegistrations(from)) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            counts.put(YearMonth.of(year, month), ((Number) row[2]).longValue());
        }
        List<MonthCount> result = new ArrayList<>();
        YearMonth cursor = YearMonth.from(from);
        YearMonth end = YearMonth.now();
        while (!cursor.isAfter(end)) {
            result.add(new MonthCount(cursor.toString(), counts.getOrDefault(cursor, 0L)));
            cursor = cursor.plusMonths(1);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<LawyerWorkload> lawyerWorkload() {
        Map<Long, Lawyer> lawyers = new LinkedHashMap<>();
        for (Lawyer lawyer : lawyerRepository.findAll()) {
            lawyers.put(lawyer.getId(), lawyer);
        }
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : caseRepository.lawyerWorkload(EnumSet.of(CaseStatus.CLOSED, CaseStatus.JUDGMENT))) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[2]).longValue());
        }
        List<LawyerWorkload> result = new ArrayList<>();
        for (Lawyer lawyer : lawyers.values()) {
            long active = counts.getOrDefault(lawyer.getId(), 0L);
            int capacity = Math.max(lawyer.getMaxActiveCases(), 1);
            int utilization = (int) Math.round(Math.min(100.0, active * 100.0 / capacity));
            result.add(new LawyerWorkload(lawyer.getId(), lawyer.getUser().getFullName(),
                    active, capacity, utilization));
        }
        result.sort((a, b) -> Long.compare(b.activeCases(), a.activeCases()));
        return result;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "analyticsFinancial", key = "'financial'")
    public FinancialSummary financial() {
        BigDecimal totalInvoiced = invoiceRepository.sumTotalInvoiced(InvoiceStatus.VOID);
        BigDecimal totalPaid = invoiceRepository.sumTotalPaid(InvoiceStatus.VOID);
        BigDecimal outstanding = invoiceRepository.sumOutstanding(OUTSTANDING_EXCLUDED);
        BigDecimal expenses = expenseRepository.sumAll();
        List<MonthAmount> revenue = monthlyRevenue();
        BigDecimal thisMonth = revenue.isEmpty() ? BigDecimal.ZERO
                : revenue.get(revenue.size() - 1).amount();
        return new FinancialSummary(totalInvoiced, totalPaid, outstanding, expenses, thisMonth,
                invoiceRepository.countByStatus(InvoiceStatus.DRAFT), unpaidCount(), revenue);
    }

    @Transactional(readOnly = true)
    public List<NameCount> caseProgress() {
        List<NameCount> result = new ArrayList<>();
        for (Object[] row : caseRepository.countByStatusGrouped()) {
            result.add(new NameCount(String.valueOf(row[0]), ((Number) row[1]).longValue()));
        }
        return result;
    }

    private List<MonthAmount> monthlyRevenue() {
        LocalDate from = LocalDate.now().minusMonths(11).withDayOfMonth(1);
        Map<YearMonth, BigDecimal> amounts = new HashMap<>();
        for (Payment payment : paymentRepository.findAll()) {
            if (payment.getStatus() != PaymentStatus.COMPLETED || payment.getPaidAt() == null) {
                continue;
            }
            YearMonth month = YearMonth.from(LocalDateTime.ofInstant(payment.getPaidAt(), ZoneOffset.UTC));
            if (month.atDay(1).isBefore(from)) {
                continue;
            }
            amounts.merge(month, payment.getAmount(), BigDecimal::add);
        }
        List<MonthAmount> result = new ArrayList<>();
        YearMonth cursor = YearMonth.from(from);
        YearMonth end = YearMonth.now();
        while (!cursor.isAfter(end)) {
            result.add(new MonthAmount(cursor.toString(), amounts.getOrDefault(cursor, BigDecimal.ZERO)));
            cursor = cursor.plusMonths(1);
        }
        return result;
    }

    private long unpaidCount() {
        long count = 0;
        for (InvoiceStatus status : UNPAID) {
            count += invoiceRepository.countByStatus(status);
        }
        return count;
    }
}
