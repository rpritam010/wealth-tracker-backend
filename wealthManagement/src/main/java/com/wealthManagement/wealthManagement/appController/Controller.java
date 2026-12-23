package com.wealthManagement.wealthManagement.appController;

import com.wealthManagement.wealthManagement.enums.PerformancePeriod;
import com.wealthManagement.wealthManagement.orchestrator.factory.OrchestratorFactory;
import com.wealthManagement.wealthManagement.pojo.requestBody.TransactionDataRequest;
import com.wealthManagement.wealthManagement.pojo.responseBody.AssetDetailMapper;
import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse;
import com.wealthManagement.wealthManagement.pojo.responseBody.PerformanceResponse;
import com.wealthManagement.wealthManagement.pojo.responseBody.UserDetailMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class Controller {

    private final OrchestratorFactory orchestratorFactory;

    public Controller(OrchestratorFactory orchestratorFactory) {
        this.orchestratorFactory = orchestratorFactory;
    }


    @GetMapping("/health")
    public String health() {
        return "Wealth Management Service is running 🚀 let's get rich together!";
    }

    @PostMapping("/assets")
    public List<AssetDetailMapper> getAssets(@RequestParam Long userId) {

        return orchestratorFactory
                .getAssetOrchestrator()
                .getAssets(userId);
    }
    @PostMapping("/allUsers")
    public List<UserDetailMapper> getAllUsers() {

        return orchestratorFactory
                .getUserOrchestrator()
                .getAllUsers();
    }

    @PostMapping("/addTransactionDetails")
    public List<TransactionDataRequest> casDataLoader(@RequestBody List<TransactionDataRequest> transaction) {
        return orchestratorFactory
                .getTransactionOrchestrator()
                .addTransaction(transaction);
    }

    @PostMapping("/benchmark")
    public BenchmarkResponse getBenchmark(@RequestParam Long userId) {
        return orchestratorFactory
                .getBenchmarkOrchestrator()
                .getBenchmarkData(userId);
    }
    @PostMapping("/getPerformanceDate")
    public List<PerformanceResponse> getPerformanceDate(
            @RequestParam Long userId,
            @RequestParam(required = false) PerformancePeriod period,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false, defaultValue = "false") boolean forceRefresh
    ) {
        return orchestratorFactory
                .getPerformanceOrchestrator()
                .getPerformanceData(userId, period, startDate, endDate, forceRefresh);
    }

}
