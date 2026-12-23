CREATE TABLE IF NOT EXISTS `h_fund_performance`
(
    `id`
    bigint
    NOT
    NULL
    AUTO_INCREMENT,
    `user_id`
    bigint
    NOT
    NULL,
    `asset_id`
    bigint
    NOT
    NULL,
    `period_type`
    varchar
(
    30
) NOT NULL,
    `from_date` date NOT NULL,
    `to_date` date NOT NULL,
    `data_available` tinyint
(
    1
) NOT NULL DEFAULT 0,
    `start_nav` decimal
(
    18,
    4
) DEFAULT NULL,
    `end_nav` decimal
(
    18,
    4
) DEFAULT NULL,
    `units` decimal
(
    18,
    4
) DEFAULT NULL,
    `invested_amount` decimal
(
    18,
    2
) DEFAULT NULL,
    `fund_value` decimal
(
    18,
    2
) DEFAULT NULL,
    `absolute_return` decimal
(
    18,
    2
) DEFAULT NULL,
    `absolute_return_percent` decimal
(
    10,
    4
) DEFAULT NULL,
    `xirr` decimal
(
    10,
    4
) DEFAULT NULL,
    `cagr` decimal
(
    10,
    4
) DEFAULT NULL,
    `benchmark_comparisons_json` json DEFAULT NULL,
    `calculated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY
(
    `id`
),
    UNIQUE KEY `uq_fund_perf`
(
    `user_id`,
    `asset_id`,
    `period_type`,
    `from_date`,
    `to_date`
),
    KEY `idx_fund_perf_user`
(
    `user_id`
),
    KEY `idx_fund_perf_asset`
(
    `asset_id`
),
    CONSTRAINT `fk_fund_perf_user` FOREIGN KEY
(
    `user_id`
) REFERENCES `m_user`
(
    `id`
),
    CONSTRAINT `fk_fund_perf_asset` FOREIGN KEY
(
    `asset_id`
) REFERENCES `m_asset`
(
    `id`
)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE =utf8mb4_0900_ai_ci;
