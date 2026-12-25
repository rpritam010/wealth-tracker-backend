package com.wealthManagement.wealthManagement.orchestrator.factory;

import com.wealthManagement.wealthManagement.orchestrator.asset.AssetOrchestrator;
import com.wealthManagement.wealthManagement.orchestrator.benchmark.BenchmarkOrchestrator;
import com.wealthManagement.wealthManagement.orchestrator.performance.PerformanceOrchestrator;
import com.wealthManagement.wealthManagement.orchestrator.transaction.TransactionOrchestrator;
import com.wealthManagement.wealthManagement.orchestrator.user.UserOrchestrator;
import org.springframework.stereotype.Component;

@Component
public final class OrchestratorFactory {

    private final AssetOrchestrator assetOrchestrator;
    private final UserOrchestrator userOrchestrator;
    private final TransactionOrchestrator transactionOrchestrator;
    private final PerformanceOrchestrator performanceOrchestrator;
    private final BenchmarkOrchestrator benchmarkOrchestrator;

    public OrchestratorFactory(AssetOrchestrator assetOrchestrator,
                               UserOrchestrator userOrchestrator,
                               TransactionOrchestrator transactionOrchestrator,
                               PerformanceOrchestrator performanceOrchestrator,
                               BenchmarkOrchestrator benchmarkOrchestrator) {
        this.assetOrchestrator = assetOrchestrator;
        this.userOrchestrator = userOrchestrator;
        this.transactionOrchestrator = transactionOrchestrator;
        this.performanceOrchestrator = performanceOrchestrator;
        this.benchmarkOrchestrator = benchmarkOrchestrator;
    }

    public AssetOrchestrator getAssetOrchestrator() {
        return assetOrchestrator;
    }

    public UserOrchestrator getUserOrchestrator() {
        return userOrchestrator;
    }

    public TransactionOrchestrator getTransactionOrchestrator() {
        return transactionOrchestrator;
    }

    public PerformanceOrchestrator getPerformanceOrchestrator() {
        return performanceOrchestrator;
    }

    public BenchmarkOrchestrator getBenchmarkOrchestrator() {
        return benchmarkOrchestrator;
    }
}
