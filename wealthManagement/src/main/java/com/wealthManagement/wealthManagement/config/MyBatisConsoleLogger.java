package com.wealthManagement.wealthManagement.config;

import org.apache.ibatis.logging.Log;

/** Formats MyBatis SQL logging for readable console output. */
public class MyBatisConsoleLogger implements Log {

    private static final String PREPARING_PREFIX = "==>  Preparing:";
    private static final String PARAMETERS_PREFIX = "==> Parameters:";

    private final String mapperName;

    public MyBatisConsoleLogger(String loggerName) {
        String[] parts = loggerName.split("\\.");
        this.mapperName = parts.length > 1 ? parts[parts.length - 2] : parts[0];
    }

    @Override
    public boolean isDebugEnabled() {
        return true;
    }

    @Override
    public boolean isTraceEnabled() {
        return false;
    }

    @Override
    public void error(String message, Throwable error) {
        System.err.println(message);
        if (error != null) {
            error.printStackTrace(System.err);
        }
    }

    @Override
    public void error(String message) {
        System.err.println(message);
    }

    @Override
    public void warn(String message) {
        System.err.println(message);
    }

    @Override
    public void debug(String message) {
        if (message.startsWith(PREPARING_PREFIX)) {
            System.out.println("Processing Entity :- " + mapperName);
            System.out.println("preparing sql :- " + message.substring(PREPARING_PREFIX.length()).trim());
        } else if (message.startsWith(PARAMETERS_PREFIX)) {
            System.out.println("parameters :- " + message.substring(PARAMETERS_PREFIX.length()).trim());
        }
    }

    @Override
    public void trace(String message) {
        // Trace-level row logging is intentionally omitted.
    }
}
