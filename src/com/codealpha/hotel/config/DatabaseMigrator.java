package com.codealpha.hotel.config;

import com.codealpha.hotel.util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public final class DatabaseMigrator {

    private record Migration(int version, String description, List<String> statements) {
    }

    private static final List<Migration> MIGRATIONS = List.of(
        new Migration(
            1,
            "Initial hotel schema: users, rooms, bookings, payments, audit_log",
            List.of(
                """
                CREATE TABLE IF NOT EXISTS users (
                    id                   INTEGER PRIMARY KEY AUTOINCREMENT,
                    username             TEXT NOT NULL UNIQUE,
                    full_name            TEXT NOT NULL,
                    email                TEXT NOT NULL,
                    phone                TEXT NOT NULL,
                    role                 TEXT NOT NULL CHECK (role IN ('CUSTOMER', 'ADMIN')),
                    password_hash        TEXT NOT NULL,
                    salt                 TEXT NOT NULL,
                    active               INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
                    must_change_password INTEGER NOT NULL DEFAULT 0 CHECK (must_change_password IN (0, 1)),
                    failed_attempts      INTEGER NOT NULL DEFAULT 0,
                    locked_until         TEXT,
                    created_at           TEXT NOT NULL
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS rooms (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    number          TEXT NOT NULL UNIQUE,
                    category        TEXT NOT NULL,
                    price_per_night INTEGER NOT NULL CHECK (price_per_night > 0),
                    capacity        INTEGER NOT NULL CHECK (capacity > 0),
                    floor           INTEGER NOT NULL,
                    description     TEXT NOT NULL DEFAULT '',
                    active          INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS bookings (
                    id           INTEGER PRIMARY KEY AUTOINCREMENT,
                    booking_code TEXT NOT NULL UNIQUE,
                    user_id      INTEGER NOT NULL,
                    room_id      INTEGER NOT NULL,
                    check_in     TEXT NOT NULL,
                    check_out    TEXT NOT NULL,
                    nights       INTEGER NOT NULL CHECK (nights > 0),
                    amount       INTEGER NOT NULL CHECK (amount >= 0),
                    status       TEXT NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED', 'CHECKED_IN', 'CHECKED_OUT')),
                    created_at   TEXT NOT NULL,
                    cancelled_at TEXT,
                    CHECK (check_out > check_in),
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
                    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE RESTRICT
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS payments (
                    id               INTEGER PRIMARY KEY AUTOINCREMENT,
                    booking_id       INTEGER NOT NULL,
                    method           TEXT NOT NULL CHECK (method IN ('CARD', 'UPI', 'PAY_AT_HOTEL')),
                    masked_reference TEXT NOT NULL,
                    amount           INTEGER NOT NULL CHECK (amount >= 0),
                    status           TEXT NOT NULL CHECK (status IN ('PAID', 'PENDING', 'REFUNDED')),
                    paid_at          TEXT,
                    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE RESTRICT
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS audit_log (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    actor_id   INTEGER,
                    action     TEXT NOT NULL,
                    entity     TEXT NOT NULL,
                    entity_id  INTEGER,
                    details    TEXT NOT NULL DEFAULT '',
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL
                )
                """,
                "CREATE INDEX IF NOT EXISTS idx_users_username ON users(username)",
                "CREATE INDEX IF NOT EXISTS idx_bookings_room_dates ON bookings(room_id, check_in, check_out)",
                "CREATE INDEX IF NOT EXISTS idx_bookings_user_id ON bookings(user_id)",
                "CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status)",
                "CREATE INDEX IF NOT EXISTS idx_payments_booking_id ON payments(booking_id)",
                "CREATE INDEX IF NOT EXISTS idx_audit_created_at ON audit_log(created_at)"
            )
        )
    );

    private DatabaseMigrator() {
    }

    public static void migrate(ConnectionProvider provider) {
        try {
            provider.inTransactionVoid(conn -> {
                try (Statement st = conn.createStatement()) {
                    st.execute("""
                        CREATE TABLE IF NOT EXISTS schema_version (
                            version     INTEGER PRIMARY KEY,
                            description TEXT NOT NULL,
                            applied_at  TEXT NOT NULL
                        )
                        """);
                }

                int currentVersion = getCurrentVersion(conn);
                for (Migration migration : MIGRATIONS) {
                    if (migration.version() > currentVersion) {
                        for (String sql : migration.statements()) {
                            try (Statement st = conn.createStatement()) {
                                st.execute(sql);
                            }
                        }
                        recordVersion(conn, migration);
                    }
                }
            });
        } catch (SQLException e) {
            throw new IllegalStateException("Database migration failed", e);
        }
    }

    private static int getCurrentVersion(Connection conn) throws SQLException {
        String sql = "SELECT COALESCE(MAX(version), 0) FROM schema_version";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void recordVersion(Connection conn, Migration migration) throws SQLException {
        String sql = "INSERT INTO schema_version(version, description, applied_at) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, migration.version());
            ps.setString(2, migration.description());
            ps.setString(3, DateUtil.nowIso());
            ps.executeUpdate();
        }
    }
}