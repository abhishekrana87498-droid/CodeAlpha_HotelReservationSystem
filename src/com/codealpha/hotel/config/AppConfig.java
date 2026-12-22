package com.codealpha.hotel.config;

import java.nio.file.Path;

public final class AppConfig {

    public static final String APP_NAME = "CodeAlpha Hotel Reservation System";
    public static final Path DATA_DIR = Path.of("data");
    public static final Path EXPORTS_DIR = Path.of("exports");
    public static final Path DB_PATH = DATA_DIR.resolve("hotel.db");
    public static final Path LOG_PATH = DATA_DIR.resolve("app.log");

    public static final int MAX_LOGIN_ATTEMPTS = 5;
    public static final int LOCKOUT_MINUTES = 2;

    private AppConfig() {
    }

    public static String defaultJdbcUrl() {
        return "jdbc:sqlite:" + DB_PATH.toString().replace('\\', '/');
    }
}