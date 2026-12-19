package com.wealthManagement.wealthManagement.orchestrator.base;

import com.wealthManagement.wealthManagement.pojo.responseBody.PerformanceResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public abstract class BaseOrchestrator {

    protected final Logger logger = LoggerFactory.getLogger(this.getClass());

    protected void logRequest(String apiName) {
        logger.info("Executing API : {}", apiName);
    }

    protected void validateUserId(Long userId) {

    }
}