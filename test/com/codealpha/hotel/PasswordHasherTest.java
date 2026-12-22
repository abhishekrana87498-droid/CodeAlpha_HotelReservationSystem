package com.codealpha.hotel;

import com.codealpha.hotel.util.PasswordHasher;

public final class PasswordHasherTest {

    private PasswordHasherTest() {
    }

    public static void register() {
        TestRunner.test("PasswordHasher verifies matching password", () -> {
            PasswordHasher.HashedPassword hashed = PasswordHasher.hash("HotelPass99".toCharArray());
            TestRunner.assertTrue(
                PasswordHasher.verify("HotelPass99".toCharArray(), hashed.hashBase64(), hashed.saltBase64()),
                "Expected valid password to verify"
            );
        });

        TestRunner.test("PasswordHasher rejects wrong password", () -> {
            PasswordHasher.HashedPassword hashed = PasswordHasher.hash("HotelPass99".toCharArray());
            TestRunner.assertFalse(
                PasswordHasher.verify("WrongPass99".toCharArray(), hashed.hashBase64(), hashed.saltBase64()),
                "Expected wrong password to fail verification"
            );
        });

        TestRunner.test("PasswordHasher uses unique per-user salts", () -> {
            PasswordHasher.HashedPassword h1 = PasswordHasher.hash("SamePass123".toCharArray());
            PasswordHasher.HashedPassword h2 = PasswordHasher.hash("SamePass123".toCharArray());
            TestRunner.assertFalse(h1.saltBase64().equals(h2.saltBase64()), "Expected distinct random salts");
            TestRunner.assertFalse(h1.hashBase64().equals(h2.hashBase64()), "Expected distinct hashes");
        });
    }
}