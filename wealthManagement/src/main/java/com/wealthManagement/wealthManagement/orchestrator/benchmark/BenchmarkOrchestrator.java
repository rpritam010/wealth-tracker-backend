package com.wealthManagement.wealthManagement.orchestrator.benchmark;

import com.wealthManagement.wealthManagement.joiner.service.BenchmarkService;
import com.wealthManagement.wealthManagement.orchestrator.base.BaseOrchestrator;
import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse;
import org.springframework.stereotype.Component;

@Component
public class BenchmarkOrchestrator extends BaseOrchestrator {

    private final BenchmarkService benchmarkService;

    public BenchmarkOrchestrator(BenchmarkService benchmarkService) {
        this.benchmarkService = benchmarkService;
    }

    public BenchmarkResponse getBenchmarkData(Long userId) {
        logRequest("GET_BENCHMARK_DATA");
        validateUserId(userId);
        return benchmarkService.getBenchmarkData(userId);
    }
}
