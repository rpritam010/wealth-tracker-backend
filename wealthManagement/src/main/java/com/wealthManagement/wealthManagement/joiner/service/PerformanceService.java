package com.wealthManagement.wealthManagement.joiner.service;

import com.wealthManagement.wealthManagement.enums.PerformancePeriod;
import com.wealthManagement.wealthManagement.pojo.responseBody.PerformanceResponse;

import java.util.List;

public interface PerformanceService {

    List<PerformanceResponse> getPerformanceByUserId(Long userId);

    List<PerformanceResponse> getPerformance(
            Long userId,
            PerformancePeriod period,
            String startDate,
            String endDate,
            boolean forceRefresh
    );
}
