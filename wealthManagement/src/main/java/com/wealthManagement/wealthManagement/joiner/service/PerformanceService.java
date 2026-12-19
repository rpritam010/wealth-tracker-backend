package com.wealthManagement.wealthManagement.joiner.service;

import com.wealthManagement.wealthManagement.pojo.responseBody.PerformanceResponse;

import java.util.List;

public interface PerformanceService {
    List<PerformanceResponse> getPerformanceByUserId(Long userId);
}
