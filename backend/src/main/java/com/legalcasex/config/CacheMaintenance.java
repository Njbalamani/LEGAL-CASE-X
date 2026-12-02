package com.legalcasex.config;

import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CacheMaintenance {

    private final CacheManager cacheManager;

    public CacheMaintenance(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Scheduled(fixedDelayString = "${legalcasex.cache.refresh-ms:30000}")
    public void refreshAnalyticsCaches() {
        var dashboard = cacheManager.getCache("analyticsDashboard");
        if (dashboard != null) {
            dashboard.clear();
        }
        var financial = cacheManager.getCache("analyticsFinancial");
        if (financial != null) {
            financial.clear();
        }
    }
}
