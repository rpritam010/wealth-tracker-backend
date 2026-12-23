package com.wealthManagement.wealthManagement.joiner.service;

import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse;

public interface BenchmarkService {
    BenchmarkResponse getBenchmarkData(Long userId);
}
