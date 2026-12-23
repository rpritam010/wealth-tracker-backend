package com.wealthManagement.wealthManagement.constants;

public final class wealthManagementConstants {

    // HTTP Headers
    public static final String BROWSER_USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    // Transaction & CAS parsing constants
    public static final String STAMP_DUTY_TAX = "STAMP_DUTY_TAX";
    public static final String SCHEME_PREFIX = "Scheme=";
    public static final String NOTES_DELIMITER_REGEX = "\\|";
    public static final long SECONDS_PER_DAY = 86_400L;
    // Yahoo Finance query parameter names
    public static final String PARAM_PERIOD_1 = "period1";
    public static final String PARAM_PERIOD_2 = "period2";
    public static final String PARAM_INTERVAL = "interval";
    // Default benchmark property fallbacks
    public static final String DEFAULT_INTERVAL = "1d";
    public static final long DEFAULT_REQUEST_DELAY_MS = 150L;
    public static final int DEFAULT_HOLIDAY_LOOKBACK_DAYS = 5;
    // Yahoo Finance JSON field names
    public static final String FIELD_CHART = "chart";
    public static final String FIELD_RESULT = "result";
    public static final String FIELD_ERROR = "error";
    public static final String FIELD_META = "meta";
    public static final String FIELD_CURRENT_TRADING_PERIOD = "currentTradingPeriod";
    public static final String FIELD_PRE = "pre";
    public static final String FIELD_REGULAR = "regular";
    public static final String FIELD_POST = "post";
    public static final String FIELD_TIMESTAMP = "timestamp";
    public static final String FIELD_INDICATORS = "indicators";
    public static final String FIELD_QUOTE = "quote";
    public static final String FIELD_ADJCLOSE = "adjclose";
    public static final String FIELD_VALID_RANGES = "validRanges";
    public static final String FIELD_VOLUME = "volume";
    public static final String FIELD_OPEN = "open";
    public static final String FIELD_HIGH = "high";
    public static final String FIELD_LOW = "low";
    public static final String FIELD_CLOSE = "close";
    // Performance & Transaction Type constants
    public static final String TXN_PURCHASE = "PURCHASE";
    public static final String TXN_PURCHASE_SIP = "PURCHASE_SIP";
    public static final String TXN_SWITCH_IN = "SWITCH_IN";
    public static final String TXN_STT_TAX = "STT_TAX";
    public static final String TXN_REDEMPTION = "REDEMPTION";
    public static final String TXN_SWITCH_OUT = "SWITCH_OUT";
    public static final String TXN_DIVIDEND_PAYOUT = "DIVIDEND_PAYOUT";
    // Financial calculation parameters
    public static final int METRIC_SCALE = 4;
    public static final double DAYS_PER_YEAR = 365.0;
    public static final double XIRR_INITIAL_GUESS = 0.10;
    public static final double XIRR_TOLERANCE = 1e-7;
    public static final int XIRR_MAX_ITERATIONS = 100;
    public static final double XIRR_MIN_RATE = -0.9999;
    public static final double XIRR_MAX_RATE = 10.0;
    public static final double XIRR_ABS_BOUND = 100.0;
    private wealthManagementConstants() {
        // Global constants utility class
    }
}
