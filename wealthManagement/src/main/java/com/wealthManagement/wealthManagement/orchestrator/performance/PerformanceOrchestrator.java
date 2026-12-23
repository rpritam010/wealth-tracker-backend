package com.wealthManagement.wealthManagement.orchestrator.performance;

import com.wealthManagement.wealthManagement.enums.PerformancePeriod;
import com.wealthManagement.wealthManagement.joiner.service.PerformanceService;
import com.wealthManagement.wealthManagement.orchestrator.base.BaseOrchestrator;
import com.wealthManagement.wealthManagement.pojo.responseBody.PerformanceResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class PerformanceOrchestrator extends BaseOrchestrator {

    private final PerformanceService performanceService;

    public PerformanceOrchestrator(PerformanceService performanceService) {
        this.performanceService = performanceService;
    }

    public List<PerformanceResponse> getPerformanceData(Long userId) {
        return getPerformanceData(userId, null, null, null, false);
    }

    public List<PerformanceResponse> getPerformanceData(
            Long userId,
            PerformancePeriod period,
            String startDate,
            String endDate,
            boolean forceRefresh
    ) {
        logRequest("GET_PERFORMANCE_DATA");
        validateUserId(userId);
        validateDateRange(period, startDate, endDate);
        return performanceService.getPerformance(userId, period, startDate, endDate, forceRefresh);
    }

    private void validateDateRange(PerformancePeriod period, String startDate, String endDate) {
        if (period == PerformancePeriod.CUSTOM) {
            if (startDate == null || startDate.isBlank() || endDate == null || endDate.isBlank()) {
                throw new IllegalArgumentException("startDate and endDate are required when period is CUSTOM");
            }
            LocalDate from = LocalDate.parse(startDate.trim());
            LocalDate to = LocalDate.parse(endDate.trim());
            if (from.isAfter(to)) {
                throw new IllegalArgumentException("startDate must be on or before endDate");
            }
        } else {
            if (startDate != null && !startDate.isBlank()) {
                LocalDate.parse(startDate.trim());
            }
            if (endDate != null && !endDate.isBlank()) {
                LocalDate.parse(endDate.trim());
            }
        }
    }
}
