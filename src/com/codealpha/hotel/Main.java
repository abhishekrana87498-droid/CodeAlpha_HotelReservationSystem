package com.codealpha.hotel;

import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.config.DataSeeder;
import com.codealpha.hotel.config.DatabaseMigrator;
import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.controller.AuthController;
import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.controller.SessionContext;
import com.codealpha.hotel.dao.AuditLogDao;
import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.dao.PaymentDao;
import com.codealpha.hotel.dao.RoomDao;
import com.codealpha.hotel.dao.UserDao;
import com.codealpha.hotel.dao.sqlite.SqliteAuditLogDao;
import com.codealpha.hotel.dao.sqlite.SqliteBookingDao;
import com.codealpha.hotel.dao.sqlite.SqlitePaymentDao;
import com.codealpha.hotel.dao.sqlite.SqliteRoomDao;
import com.codealpha.hotel.dao.sqlite.SqliteUserDao;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.service.AuditService;
import com.codealpha.hotel.service.AuthService;
import com.codealpha.hotel.service.BookingService;
import com.codealpha.hotel.service.CustomerService;
import com.codealpha.hotel.service.ReportService;
import com.codealpha.hotel.service.RoomService;
import com.codealpha.hotel.util.AppLogger;
import com.codealpha.hotel.view.admin.AdminFrame;
import com.codealpha.hotel.view.common.AuthFrame;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.customer.CustomerFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            AppLogger.error("Uncaught exception on thread " + thread.getName(), throwable);
        });

        ConnectionProvider provider = ConnectionProvider.defaultProvider();
        DatabaseMigrator.migrate(provider);

        UserDao userDao = new SqliteUserDao();
        RoomDao roomDao = new SqliteRoomDao();
        BookingDao bookingDao = new SqliteBookingDao();
        PaymentDao paymentDao = new SqlitePaymentDao();
        AuditLogDao auditLogDao = new SqliteAuditLogDao();

        DataSeeder.seedIfEmpty(provider, userDao, roomDao, auditLogDao);

        AuditService auditService = new AuditService(provider, auditLogDao);
        AuthService authService = new AuthService(provider, userDao, auditService);
        RoomService roomService = new RoomService(provider, roomDao, bookingDao, auditService);
        BookingService bookingService = new BookingService(provider, bookingDao, roomDao, paymentDao, auditService);
        CustomerService customerService = new CustomerService(provider, userDao, auditService);
        ReportService reportService = new ReportService(provider, bookingDao, roomDao, auditService);

        SessionContext session = new SessionContext();
        AuthController authController = new AuthController(session, authService);
        CustomerController customerController = new CustomerController(
            session, roomService, bookingService, customerService, authService
        );
        AdminController adminController = new AdminController(
            session, roomService, bookingService, customerService, reportService, auditService
        );

        SwingUtilities.invokeLater(() -> {
            try {
                ThemeManager.initLookAndFeel();
                showAuth(authController, customerController, adminController);
            } catch (Throwable t) {
                AppLogger.error("Fatal UI startup error", t);
                JOptionPane.showMessageDialog(
                    null,
                    "Unable to start application: " + t.getMessage(),
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE
                );
                System.exit(1);
            }
        });
    }

    private static void showAuth(
        AuthController authController,
        CustomerController customerController,
        AdminController adminController
    ) {
        AuthFrame authFrame = new AuthFrame(authController, user -> {
            routeByRole(user, authController, customerController, adminController);
        });
        authFrame.setVisible(true);
    }

    private static void routeByRole(
        User user,
        AuthController authController,
        CustomerController customerController,
        AdminController adminController
    ) {
        Runnable reopenAuth = () -> showAuth(authController, customerController, adminController);
        if (user.isAdmin()) {
            new AdminFrame(adminController, reopenAuth).setVisible(true);
        } else {
            new CustomerFrame(customerController, reopenAuth).setVisible(true);
        }
    }
}