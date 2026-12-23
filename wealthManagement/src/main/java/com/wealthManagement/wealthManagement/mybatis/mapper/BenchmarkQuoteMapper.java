package com.wealthManagement.wealthManagement.mybatis.mapper;

import com.wealthManagement.wealthManagement.pojo.dto.BenchmarkHistoryFlatDto;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BenchmarkQuoteMapper {
    void insertBenchmarkHistory(BenchmarkHistoryFlatDto dto);
}
