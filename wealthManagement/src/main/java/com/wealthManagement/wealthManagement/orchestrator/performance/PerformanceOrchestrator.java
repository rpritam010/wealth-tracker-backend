package com.wealthManagement.wealthManagement.orchestrator.performance;

import com.wealthManagement.wealthManagement.joiner.service.PerformanceService;
import com.wealthManagement.wealthManagement.orchestrator.base.BaseOrchestrator;
import com.wealthManagement.wealthManagement.pojo.responseBody.PerformanceResponse;
import org.springframework.stereotype.Component;

import java.util.List;
@Component
public class PerformanceOrchestrator extends BaseOrchestrator {

    PerformanceService performanceService;

    public List<PerformanceResponse> getPerformanceData(Long userId) {
        logRequest("GET_PERFORMANCE_DATA");
        validateUserId(userId);

        return performanceService.getPerformanceByUserId(userId);
    }
}
