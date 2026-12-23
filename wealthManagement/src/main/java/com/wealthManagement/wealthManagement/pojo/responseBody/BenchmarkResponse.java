package com.wealthManagement.wealthManagement.pojo.responseBody;

import java.util.List;

public class BenchmarkResponse {
    private Long userId;
    private List<BenchmarkItem> benchmarks;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public List<BenchmarkItem> getBenchmarks() {
        return benchmarks;
    }

    public void setBenchmarks(List<BenchmarkItem> benchmarks) {
        this.benchmarks = benchmarks;
    }

    public static class BenchmarkItem {
        private String fundName;
        private String transactionDate;
        private AssetDetailMapper assetDetail;
        private List<BenchmarkResult> benchmarksData;

        public String getFundName() {
            return fundName;
        }

        public void setFundName(String fundName) {
            this.fundName = fundName;
        }

        public String getTransactionDate() {
            return transactionDate;
        }

        public void setTransactionDate(String transactionDate) {
            this.transactionDate = transactionDate;
        }

        public AssetDetailMapper getAssetDetail() {
            return assetDetail;
        }

        public void setAssetDetail(AssetDetailMapper assetDetail) {
            this.assetDetail = assetDetail;
        }

        public List<BenchmarkResult> getBenchmarksData() {
            return benchmarksData;
        }

        public void setBenchmarksData(List<BenchmarkResult> benchmarksData) {
            this.benchmarksData = benchmarksData;
        }

        public static class BenchmarkResult {
            private String ticker;
            private String benchmarkName;
            private Object priceData;

            public String getTicker() {
                return ticker;
            }

            public void setTicker(String ticker) {
                this.ticker = ticker;
            }

            public String getBenchmarkName() {
                return benchmarkName;
            }

            public void setBenchmarkName(String benchmarkName) {
                this.benchmarkName = benchmarkName;
            }

            public Object getPriceData() {
                return priceData;
            }

            public void setPriceData(Object priceData) {
                this.priceData = priceData;
            }
        }
    }
}

