package com.codealpha.hotel.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class ConnectionProvider {

    @FunctionalInterface
    public interface SqlFunction<T> {
        T apply(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlConsumer {
        void accept(Connection conn) throws SQLException;
    }

    private final String jdbcUrl;
    private final Properties immediateProps;
    private final Properties defaultProps;

    public ConnectionProvider(Path dbPath) {
        ensureDirectories(dbPath);
        this.jdbcUrl = "jdbc:sqlite:" + dbPath.toString().replace('\\', '/');
        this.defaultProps = buildProps("DEFERRED");
        this.immediateProps = buildProps("IMMEDIATE");
        enableWalMode();
    }

    public static ConnectionProvider defaultProvider() {
        try {
            Files.createDirectories(AppConfig.EXPORTS_DIR);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create exports directory", e);
        }
        return new ConnectionProvider(AppConfig.DB_PATH);
    }

    private static void ensureDirectories(Path dbPath) {
        Path parent = dbPath.toAbsolutePath().getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to create database directory: " + parent, e);
            }
        }
    }

    private static Properties buildProps(String transactionMode) {
        Properties props = new Properties();
        props.setProperty("foreign_keys", "true");
        props.setProperty("busy_timeout", "5000");
        props.setProperty("transaction_mode", transactionMode);
        return props;
    }

    private void enableWalMode() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl, defaultProps);
             Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode = WAL;");
            st.execute("PRAGMA foreign_keys = ON;");
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize SQLite WAL mode", e);
        }
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl, defaultProps);
        enforcePragmas(conn);
        return conn;
    }

    public <T> T inReadOnly(SqlFunction<T> work) throws SQLException {
        try (Connection conn = getConnection()) {
            return work.apply(conn);
        }
    }

    public <T> T inTransaction(SqlFunction<T> work) throws SQLException {
        try (Connection conn = DriverManager.getConnection(jdbcUrl, immediateProps)) {
            enforcePragmas(conn);
            conn.setAutoCommit(false);
            try {
                T result = work.apply(conn);
                conn.commit();
                return result;
            } catch (Throwable ex) {
                try {
                    conn.rollback();
                } catch (SQLException suppressed) {
                    ex.addSuppressed(suppressed);
                }
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException runEx) {
                    throw runEx;
                }
                throw new SQLException("Transaction aborted", ex);
            }
        }
    }

    public void inTransactionVoid(SqlConsumer work) throws SQLException {
        inTransaction(conn -> {
            work.accept(conn);
            return null;
        });
    }

    private static void enforcePragmas(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
            st.execute("PRAGMA busy_timeout = 5000;");
        }
    }
}