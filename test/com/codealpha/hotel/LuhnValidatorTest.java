package com.codealpha.hotel;

import com.codealpha.hotel.util.LuhnValidator;

public final class LuhnValidatorTest {

    private LuhnValidatorTest() {
    }

    public static void register() {
        TestRunner.test("LuhnValidator accepts valid card numbers with spaces/hyphens", () -> {
            TestRunner.assertTrue(LuhnValidator.isValid("4111 1111 1111 1111"), "4111... should pass Luhn");
            TestRunner.assertTrue(LuhnValidator.isValid("5500-0000-0000-0004"), "5500... should pass Luhn");
        });

        TestRunner.test("LuhnValidator rejects invalid check digit and malformed lengths", () -> {
            TestRunner.assertFalse(LuhnValidator.isValid("4111 1111 1111 1112"), "Bad check digit must fail");
            TestRunner.assertFalse(LuhnValidator.isValid("12345"), "Short card number must fail");
            TestRunner.assertFalse(LuhnValidator.isValid("4111 1111 111A 1111"), "Non-digits must fail");
        });

        TestRunner.test("LuhnValidator masks all except last 4 digits", () -> {
            TestRunner.assertEquals(
                "**** **** **** 1111",
                LuhnValidator.maskCardNumber("4111 1111 1111 1111"),
                "Masked card format mismatch"
            );
        });
    }
}