package com.legalcasex.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record NameCount(String name, long count) {
    }

    public record MonthCount(String month, long count) {
    }

    public record LawyerWorkload(Long lawyerId, String name, long activeCases, int capacity,
                                 int utilizationPercent) {
    }

    public record FinancialSummary(
            BigDecimal totalInvoiced, BigDecimal totalPaid, BigDecimal outstanding,
            BigDecimal totalExpenses, BigDecimal revenueThisMonth, long draftInvoices,
            long unpaidInvoices, List<MonthAmount> monthlyRevenue
    ) {
    }

    public record MonthAmount(String month, BigDecimal amount) {
    }

    public record Dashboard(
            long totalCases, long activeCases, long closedCases, long pendingHearings,
            long hearingsToday, long totalClients, long activeClients, long totalLawyers,
            long availableLawyers, long openTasks, long overdueTasks, long totalInvoices,
            long unpaidInvoices, BigDecimal totalRevenue, BigDecimal outstandingAmount,
            BigDecimal totalExpenses, List<NameCount> caseCategories, List<NameCount> caseStatuses,
            List<MonthCount> monthlyRegistrations, List<LawyerWorkload> lawyerWorkload,
            List<MonthAmount> monthlyRevenue
    ) {
    }
}
