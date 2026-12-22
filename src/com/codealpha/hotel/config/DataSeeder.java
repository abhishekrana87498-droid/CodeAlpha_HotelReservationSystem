package com.codealpha.hotel.config;

import com.codealpha.hotel.dao.AuditLogDao;
import com.codealpha.hotel.dao.RoomDao;
import com.codealpha.hotel.dao.UserDao;
import com.codealpha.hotel.model.AuditEntry;
import com.codealpha.hotel.model.Role;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.AppLogger;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.PasswordHasher;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.List;

public final class DataSeeder {

    private static final String OTP_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789!@#$";
    private static final SecureRandom RANDOM = new SecureRandom();

    private DataSeeder() {
    }

    public static void seedIfEmpty(
        ConnectionProvider provider,
        UserDao userDao,
        RoomDao roomDao,
        AuditLogDao auditLogDao
    ) {
        try {
            String[] generatedOtpHolder = new String[1];

            provider.inTransactionVoid(conn -> {
                if (userDao.countByRole(conn, Role.ADMIN) == 0) {
                    String oneTimePassword = generateOneTimePassword(12);
                    PasswordHasher.HashedPassword hashed = PasswordHasher.hash(oneTimePassword.toCharArray());
                    User admin = new User(
                        0L,
                        "admin",
                        "System Administrator",
                        "admin@codealphahotel.local",
                        "+910000000000",
                        Role.ADMIN,
                        hashed.hashBase64(),
                        hashed.saltBase64(),
                        true,
                        true,
                        0,
                        null,
                        DateUtil.nowIso()
                    );
                    long adminId = userDao.insert(conn, admin);
                    auditLogDao.insert(conn, new AuditEntry(
                        0L,
                        adminId,
                        "admin",
                        "SEED_ADMIN",
                        "USER",
                        adminId,
                        "Default administrator seeded with forced password change",
                        DateUtil.nowIso()
                    ));
                    generatedOtpHolder[0] = oneTimePassword;
                }

                if (roomDao.findAll(conn, true).isEmpty()) {
                    List<Room> starterRooms = List.of(
                        new Room(0L, "101", "STANDARD", 299900L, 2, 1,
                            "Cozy queen room with garden courtyard view, Wi-Fi, and work desk.", true),
                        new Room(0L, "102", "STANDARD", 329900L, 2, 1,
                            "Twin bedded standard room with rainfall shower and breakfast option.", true),
                        new Room(0L, "201", "DELUXE", 499900L, 3, 2,
                            "Spacious king room with private balcony, espresso bar, and smart TV.", true),
                        new Room(0L, "202", "DELUXE", 529900L, 3, 2,
                            "Corner deluxe room with city skyline view and plush lounge seating.", true),
                        new Room(0L, "301", "EXECUTIVE", 749900L, 3, 3,
                            "Executive club room with lounge access, soaking tub, and ergonomic workspace.", true),
                        new Room(0L, "302", "EXECUTIVE", 799900L, 4, 3,
                            "Family executive room with dual queen beds and terrace seating.", true),
                        new Room(0L, "401", "SUITE", 1199900L, 4, 4,
                            "Signature heritage suite with separate living parlor, dining area, and butler service.", true),
                        new Room(0L, "402", "SUITE", 1499900L, 4, 4,
                            "Presidential panoramic suite with wrap-around terrace and private spa bath.", true)
                    );
                    for (Room room : starterRooms) {
                        long roomId = roomDao.insert(conn, room);
                        auditLogDao.insert(conn, new AuditEntry(
                            0L,
                            null,
                            "SYSTEM",
                            "SEED_ROOM",
                            "ROOM",
                            roomId,
                            "Seeded room " + room.number() + " (" + room.category() + ")",
                            DateUtil.nowIso()
                        ));
                    }
                }
            });

            if (generatedOtpHolder[0] != null) {
                System.out.println("=================================================================");
                System.out.println(" FIRST-RUN ADMIN ACCOUNT CREATED");
                System.out.println(" Username           : admin");
                System.out.println(" One-Time Password  : " + generatedOtpHolder[0]);
                System.out.println(" You will be forced to change this password on first login.");
                System.out.println("=================================================================");
                AppLogger.info("Seeded default admin account (one-time password printed to console).");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to seed initial data", e);
        }
    }

    private static String generateOneTimePassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        sb.append("ABCDEFGHJKLMNPQRSTUVWXYZ".charAt(RANDOM.nextInt(24)));
        sb.append("abcdefghjkmnpqrstuvwxyz".charAt(RANDOM.nextInt(23)));
        sb.append("23456789".charAt(RANDOM.nextInt(8)));
        sb.append("!@#$".charAt(RANDOM.nextInt(4)));
        for (int i = 4; i < length; i++) {
            sb.append(OTP_CHARS.charAt(RANDOM.nextInt(OTP_CHARS.length())));
        }
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }
}