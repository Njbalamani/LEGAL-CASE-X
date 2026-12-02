package com.legalcasex.analytics;

import com.legalcasex.analytics.dto.AnalyticsDtos.Dashboard;
import com.legalcasex.analytics.dto.AnalyticsDtos.FinancialSummary;
import com.legalcasex.analytics.dto.AnalyticsDtos.LawyerWorkload;
import com.legalcasex.analytics.dto.AnalyticsDtos.MonthCount;
import com.legalcasex.analytics.dto.AnalyticsDtos.NameCount;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT','FINANCE_OFFICER')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard() {
        return analyticsService.dashboard();
    }

    @GetMapping("/cases-by-category")
    public List<NameCount> casesByCategory() {
        return analyticsService.caseCategories();
    }

    @GetMapping("/monthly-registrations")
    public List<MonthCount> monthlyRegistrations() {
        return analyticsService.monthlyRegistrations();
    }

    @GetMapping("/lawyer-workload")
    public List<LawyerWorkload> lawyerWorkload() {
        return analyticsService.lawyerWorkload();
    }

    @GetMapping("/financial")
    public FinancialSummary financial() {
        return analyticsService.financial();
    }

    @GetMapping("/case-progress")
    public List<NameCount> caseProgress() {
        return analyticsService.caseProgress();
    }
}
