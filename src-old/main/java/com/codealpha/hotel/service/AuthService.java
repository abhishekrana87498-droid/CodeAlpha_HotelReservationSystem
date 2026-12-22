package com.codealpha.hotel.service;

import java.io.IOException;
import java.nio.file.*;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Local accounts. Only a salt and a PBKDF2 hash are stored, never the password. */
public class AuthService {
    private final Path file = Path.of("data", "users.csv");

    public void register(String user, char[] password) throws IOException {
        if (!user.matches("\\w{3,20}"))
            throw new IllegalArgumentException("Username: 3-20 letters, digits or _");
        if (password.length < 6) throw new IllegalArgumentException("Password needs at least 6 characters");
        if (find(user) != null) throw new IllegalArgumentException("Username already taken");
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder b64 = Base64.getEncoder();
        String line = user + "," + b64.encodeToString(salt) + "," + b64.encodeToString(hash(password, salt));
        Files.createDirectories(file.getParent());
        Files.write(file, List.of(line), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public boolean login(String user, char[] password) throws IOException {
        String[] f = find(user);
        if (f == null) return false;
        Base64.Decoder b64 = Base64.getDecoder();
        return MessageDigest.isEqual(hash(password, b64.decode(f[1])), b64.decode(f[2]));
    }

    private String[] find(String user) throws IOException {
        if (Files.notExists(file)) return null;
        return Files.readAllLines(file).stream().map(l -> l.split(","))
                .filter(f -> f[0].equalsIgnoreCase(user)).findFirst().orElse(null);
    }

    private static byte[] hash(char[] password, byte[] salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(password, salt, 100_000, 256)).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        }
    }
}
