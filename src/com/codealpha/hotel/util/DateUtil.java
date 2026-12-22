package com.codealpha.hotel.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public final class DateUtil {

    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private DateUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now();
    }

    public static String todayIso() {
        return today().format(ISO_DATE);
    }

    public static String nowIso() {
        return LocalDateTime.now().format(ISO_DATE_TIME);
    }

    public static String formatIso(LocalDate date) {
        return date.format(ISO_DATE);
    }

    public static LocalDate parseIsoDate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Date is required (yyyy-MM-dd)");
        }
        try {
            return LocalDate.parse(value.trim(), ISO_DATE);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid date format (expected yyyy-MM-dd): " + value, ex);
        }
    }

    public static LocalDateTime parseIsoDateTime(String value) {
        return LocalDateTime.parse(value.trim(), ISO_DATE_TIME);
    }

    public static int nightsBetween(LocalDate checkIn, LocalDate checkOut) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights <= 0) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }
        return Math.toIntExact(nights);
    }

    public static String formatDisplay(String isoDate) {
        if (isoDate == null || isoDate.isBlank()) {
            return "-";
        }
        return LocalDate.parse(isoDate, ISO_DATE).format(DISPLAY_DATE);
    }
}