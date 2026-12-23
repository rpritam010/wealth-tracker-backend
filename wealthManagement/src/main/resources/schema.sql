CREATE TABLE IF NOT EXISTS t_benchmark_history
(

    -- Result / Metadata
    `result_index`
    INT
    DEFAULT
    0,

    `meta.currency`
    VARCHAR
(
    10
),
    `meta.symbol` VARCHAR
(
    20
),
    `meta.exchangeName` VARCHAR
(
    20
),
    `meta.isCMEFuture` BOOLEAN,
    `meta.fullExchangeName` VARCHAR
(
    50
),
    `meta.instrumentType` VARCHAR
(
    30
),
    `meta.firstTradeDate` BIGINT,
    `meta.regularMarketTime` BIGINT,

    `meta.hasPrePostMarketData` BOOLEAN,
    `meta.gmtoffset` INT,
    `meta.timezone` VARCHAR
(
    50
),
    `meta.exchangeTimezoneName` VARCHAR
(
    100
),

    `meta.regularMarketPrice` DECIMAL
(
    15,
    6
),
    `meta.regularMarketChangePercent` DECIMAL
(
    10,
    6
),
    `meta.fulldayPrice` DECIMAL
(
    15,
    6
),
    `meta.fulldayChange` DECIMAL
(
    15,
    6
),
    `meta.fulldayChangePercent` DECIMAL
(
    10,
    6
),

    `meta.fiftyTwoWeekHigh` DECIMAL
(
    15,
    6
),
    `meta.fiftyTwoWeekLow` DECIMAL
(
    15,
    6
),

    `meta.regularMarketDayHigh` DECIMAL
(
    15,
    6
),
    `meta.regularMarketDayLow` DECIMAL
(
    15,
    6
),
    `meta.regularMarketVolume` BIGINT,

    `meta.longName` VARCHAR
(
    100
),
    `meta.shortName` VARCHAR
(
    100
),
    `meta.chartPreviousClose` DECIMAL
(
    15,
    6
),
    `meta.priceHint` INT,

    -- Current Trading Period: PRE
    `pre.timezone` VARCHAR
(
    50
),
    `pre.start` BIGINT,
    `pre.end` BIGINT,
    `pre.gmtoffset` INT,

    -- Current Trading Period: REGULAR
    `regular.timezone` VARCHAR
(
    50
),
    `regular.start` BIGINT,
    `regular.end` BIGINT,
    `regular.gmtoffset` INT,

    -- Current Trading Period: POST
    `post.timezone` VARCHAR
(
    50
),
    `post.start` BIGINT,
    `post.end` BIGINT,
    `post.gmtoffset` INT,

    -- Chart Metadata
    `meta.dataGranularity` VARCHAR
(
    10
),
    `meta.range` VARCHAR
(
    20
),
    `meta.validRanges` JSON,

    -- Timestamp (one row per timestamp)
    `timestamp` BIGINT NOT NULL,

    -- Indicators: Quote
    `quote.volume` BIGINT,
    `quote.open` DECIMAL
(
    15,
    6
),
    `quote.high` DECIMAL
(
    15,
    6
),
    `quote.low` DECIMAL
(
    15,
    6
),
    `quote.close` DECIMAL
(
    15,
    6
),

    -- Indicators: Adjusted Close
    `adjclose.adjclose` DECIMAL
(
    15,
    6
),

    -- Chart Error
    `chart.error` VARCHAR
(
    500
),
    PRIMARY KEY
(
    `timestamp`,
    `result_index`
)
    );
