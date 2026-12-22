package com.codealpha.hotel;

import com.codealpha.hotel.config.AppConfig;
import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.config.DataSeeder;
import com.codealpha.hotel.config.DatabaseMigrator;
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
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.PaymentMethod;
import com.codealpha.hotel.model.PaymentStatus;
import com.codealpha.hotel.model.Role;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.service.AuditService;
import com.codealpha.hotel.service.AuthService;
import com.codealpha.hotel.service.AuthorizationException;
import com.codealpha.hotel.service.BookingService;
import com.codealpha.hotel.service.RoomService;
import com.codealpha.hotel.service.ValidationException;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.PasswordHasher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

public final class BookingServiceTest {

    private BookingServiceTest() {
    }

    public static void register() {
        TestRunner.test("BookingService prevents overlapping dates and allows adjacent dates", () -> {
            withTestContext((provider, auth, rooms, bookings, admin, cust1, cust2) -> {
                Room room = rooms.findAvailableRooms(
                    DateUtil.today().plusDays(1),
                    DateUtil.today().plusDays(4),
                    null,
                    null
                ).get(0);

                LocalDate d1 = DateUtil.today().plusDays(2);
                LocalDate d2 = DateUtil.today().plusDays(5);

                BookingView first = bookings.createBooking(
                    cust1,
                    room.id(),
                    d1,
                    d2,
                    PaymentMethod.CARD,
                    "4111111111111111"
                );
                TestRunner.assertEquals(BookingStatus.CONFIRMED, first.status(), "First booking must be confirmed");
                TestRunner.assertEquals("**** **** **** 1111", first.maskedReference(), "Card must be masked");

                TestRunner.assertThrows(
                    ValidationException.class,
                    () -> bookings.createBooking(cust2, room.id(), d1.plusDays(1), d2.plusDays(1), PaymentMethod.UPI, "guest@upi"),
                    "Overlapping booking must be rejected"
                );

                BookingView adjacent = bookings.createBooking(
                    cust2,
                    room.id(),
                    d2,
                    d2.plusDays(2),
                    PaymentMethod.PAY_AT_HOTEL,
                    null
                );
                TestRunner.assertEquals(BookingStatus.CONFIRMED, adjacent.status(), "Adjacent booking should succeed");
            });
        });

        TestRunner.test("BookingService serializes concurrent bookings so double-booking is impossible", () -> {
            withTestContext((provider, auth, rooms, bookings, admin, cust1, cust2) -> {
                Room room = rooms.findAvailableRooms(
                    DateUtil.today().plusDays(10),
                    DateUtil.today().plusDays(12),
                    null,
                    null
                ).get(0);

                LocalDate checkIn = DateUtil.today().plusDays(10);
                LocalDate checkOut = DateUtil.today().plusDays(12);

                ExecutorService pool = Executors.newFixedThreadPool(2);
                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);
                AtomicInteger successes = new AtomicInteger();
                AtomicInteger rejections = new AtomicInteger();

                try {
                    Future<?> f1 = pool.submit(() -> {
                        ready.countDown();
                        start.await();
                        try {
                            bookings.createBooking(cust1, room.id(), checkIn, checkOut, PaymentMethod.CARD, "4111111111111111");
                            successes.incrementAndGet();
                        } catch (ValidationException ex) {
                            rejections.incrementAndGet();
                        }
                        return null;
                    });
                    Future<?> f2 = pool.submit(() -> {
                        ready.countDown();
                        start.await();
                        try {
                            bookings.createBooking(cust2, room.id(), checkIn, checkOut, PaymentMethod.UPI, "c2@bank");
                            successes.incrementAndGet();
                        } catch (ValidationException ex) {
                            rejections.incrementAndGet();
                        }
                        return null;
                    });

                    ready.await();
                    start.countDown();
                    f1.get();
                    f2.get();

                    TestRunner.assertEquals(1, successes.get(), "Exactly one concurrent booking must succeed");
                    TestRunner.assertEquals(1, rejections.get(), "Exactly one concurrent booking must be rejected");
                } finally {
                    pool.shutdownNow();
                }
            });
        });

        TestRunner.test("BookingService enforces ownership and refund semantics on cancel", () -> {
            withTestContext((provider, auth, rooms, bookings, admin, cust1, cust2) -> {
                List<Room> available = rooms.findAvailableRooms(
                    DateUtil.today().plusDays(20),
                    DateUtil.today().plusDays(22),
                    null,
                    null
                );
                Room r1 = available.get(0);
                BookingView cardBooking = bookings.createBooking(
                    cust1,
                    r1.id(),
                    DateUtil.today().plusDays(20),
                    DateUtil.today().plusDays(22),
                    PaymentMethod.CARD,
                    "4111111111111111"
                );

                TestRunner.assertThrows(
                    AuthorizationException.class,
                    () -> bookings.cancelBooking(cust2, cardBooking.bookingId()),
                    "Other customer must not cancel someone else's booking"
                );
                TestRunner.assertThrows(
                    AuthorizationException.class,
                    () -> bookings.searchBookingsForAdmin(cust1, null, null, null, null, null),
                    "Customer must not call admin search"
                );

                BookingService.CancellationResult cancelled = bookings.cancelBooking(cust1, cardBooking.bookingId());
                TestRunner.assertEquals(BookingStatus.CANCELLED, cancelled.booking().status(), "Status should be CANCELLED");
                TestRunner.assertEquals(PaymentStatus.REFUNDED, cancelled.booking().paymentStatus(), "Card payment must be REFUNDED");
            });
        });

        TestRunner.test("AuthService enforces 5-attempt lockout", () -> {
            withTestContext((provider, auth, rooms, bookings, admin, cust1, cust2) -> {
                for (int i = 0; i < AppConfig.MAX_LOGIN_ATTEMPTS; i++) {
                    TestRunner.assertThrows(
                        ValidationException.class,
                        () -> auth.login(cust1.username(), "WrongPass99".toCharArray()),
                        "Wrong password must fail"
                    );
                }
                ValidationException lockedEx = TestRunner.assertThrows(
                    ValidationException.class,
                    () -> auth.login(cust1.username(), "Customer123".toCharArray()),
                    "Correct password must still be rejected during lockout"
                );
                TestRunner.assertTrue(
                    lockedEx.getMessage().toLowerCase().contains("locked"),
                    "Expected lockout message, got: " + lockedEx.getMessage()
                );
            });
        });
    }

    @FunctionalInterface
    private interface ContextConsumer {
        void accept(
            ConnectionProvider provider,
            AuthService authService,
            RoomService roomService,
            BookingService bookingService,
            User admin,
            User cust1,
            User cust2
        ) throws Exception;
    }

    private static void withTestContext(ContextConsumer consumer) throws Exception {
        Path tempDb = Files.createTempFile("codealpha-hotel-test-", ".db");
        try {
            ConnectionProvider provider = new ConnectionProvider(tempDb);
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

            PasswordHasher.HashedPassword adminHash = PasswordHasher.hash("AdminTest123".toCharArray());
            User admin = provider.inTransaction(conn -> {
                long id = userDao.insert(conn, new User(
                    0L, "testadmin", "Test Admin", "ta@hotel.local", "+919999999999",
                    Role.ADMIN, adminHash.hashBase64(), adminHash.saltBase64(),
                    true, false, 0, null, DateUtil.nowIso()
                ));
                return userDao.findById(conn, id).orElseThrow();
            });

            User cust1 = authService.registerCustomer("guest_one", "Guest One", "g1@mail.com", "+919876543210", "Customer123".toCharArray());
            User cust2 = authService.registerCustomer("guest_two", "Guest Two", "g2@mail.com", "+919876543211", "Customer123".toCharArray());

            consumer.accept(provider, authService, roomService, bookingService, admin, cust1, cust2);
        } finally {
            deleteQuietly(tempDb);
            deleteQuietly(Path.of(tempDb + "-wal"));
            deleteQuietly(Path.of(tempDb + "-shm"));
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }
}