package com.codealpha.hotel.util;

import com.codealpha.hotel.config.AppConfig;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AppLogger {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Object LOCK = new Object();

    private AppLogger() {
    }

    public static void info(String message) {
        write("INFO", message, null);
    }

    public static void warn(String message) {
        write("WARN", message, null);
    }

    public static void error(String message, Throwable throwable) {
        write("ERROR", message, throwable);
    }

    private static void write(String level, String message, Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        sb.append('[').append(LocalDateTime.now().format(TS_FORMAT)).append("] ");
        sb.append('[').append(level).append("] ");
        sb.append(message == null ? "" : message).append(System.lineSeparator());

        if (throwable != null) {
            StringWriter sw = new StringWriter();
            throwable.printStackTrace(new PrintWriter(sw));
            sb.append(sw);
        }

        synchronized (LOCK) {
            try {
                if (AppConfig.LOG_PATH.getParent() != null) {
                    Files.createDirectories(AppConfig.LOG_PATH.getParent());
                }
                Files.writeString(
                    AppConfig.LOG_PATH,
                    sb.toString(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
                );
            } catch (IOException ioEx) {
                System.err.println("AppLogger write failure: " + ioEx.getMessage());
                System.err.print(sb);
            }
        }
    }
}