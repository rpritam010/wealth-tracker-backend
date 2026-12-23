package com.wealthManagement.wealthManagement.mybatis.mapper;

import com.wealthManagement.wealthManagement.pojo.dto.AssetDto;
import com.wealthManagement.wealthManagement.pojo.dto.BenchmarkHistoryFlatDto;
import com.wealthManagement.wealthManagement.pojo.dto.FundPerformanceCacheDto;
import com.wealthManagement.wealthManagement.pojo.dto.HoldingsSnapshotDto;
import com.wealthManagement.wealthManagement.pojo.responseBody.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PerformanceMapper {

    User selectUserById(@Param("userId") Long userId);

    List<AssetDto> selectAssetsByUserId(@Param("userId") Long userId);

    List<HoldingsSnapshotDto> selectLatestHoldingsByUserId(@Param("userId") Long userId);

    List<BenchmarkHistoryFlatDto> selectAllBenchmarkHistory();

    List<FundPerformanceCacheDto> selectCachedPerformancesByUserId(@Param("userId") Long userId);

    void upsertCachedPerformance(FundPerformanceCacheDto dto);

    void deleteCachedPerformanceByAsset(
            @Param("userId") Long userId,
            @Param("assetId") Long assetId
    );
}
