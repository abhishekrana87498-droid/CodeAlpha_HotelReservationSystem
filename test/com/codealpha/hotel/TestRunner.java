package com.codealpha.hotel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TestRunner {

    @FunctionalInterface
    public interface TestCase {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> FAILURES = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("Running CodeAlpha Hotel Test Suite...");
        PasswordHasherTest.register();
        LuhnValidatorTest.register();
        BookingServiceTest.register();

        System.out.println();
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (!FAILURES.isEmpty()) {
            System.err.println("Failures:");
            for (String f : FAILURES) {
                System.err.println("  - " + f);
            }
            System.exit(1);
        }
    }

    public static void test(String name, TestCase testCase) {
        try {
            testCase.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            String msg = name + " -> " + t.getClass().getSimpleName() + ": " + t.getMessage();
            FAILURES.add(msg);
            System.err.println("[FAIL] " + msg);
            t.printStackTrace(System.err);
        }
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    public static <T extends Throwable> T assertThrows(Class<T> expectedType, TestCase action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return expectedType.cast(t);
            }
            throw new AssertionError(
                message + " (expected " + expectedType.getSimpleName() + " but caught " + t.getClass().getSimpleName() + ")",
                t
            );
        }
        throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + " but nothing was thrown)");
    }
}