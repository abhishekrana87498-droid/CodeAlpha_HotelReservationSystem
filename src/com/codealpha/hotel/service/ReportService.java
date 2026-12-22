package com.codealpha.hotel.service;

import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.dao.RoomDao;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.CategoryCount;
import com.codealpha.hotel.model.DailyRevenue;
import com.codealpha.hotel.model.DashboardStats;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.ExcelExporter;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportService {

    public record OccupancySummary(int totalRooms, int occupiedToday, double occupancyPercent, int activeBookings) {
    }

    private final ConnectionProvider provider;
    private final BookingDao bookingDao;
    private final RoomDao roomDao;
    private final AuditService auditService;

    public ReportService(
        ConnectionProvider provider,
        BookingDao bookingDao,
        RoomDao roomDao,
        AuditService auditService
    ) {
        this.provider = provider;
        this.bookingDao = bookingDao;
        this.roomDao = roomDao;
        this.auditService = auditService;
    }

    public DashboardStats getDashboardStats(User actor) {
        AuditService.requireAdmin(actor);
        LocalDate today = DateUtil.today();
        String todayIso = DateUtil.formatIso(today);
        String monthStartIso = DateUtil.formatIso(today.withDayOfMonth(1));
        try {
            return provider.inReadOnly(conn -> {
                int totalActiveRooms = roomDao.countActiveRooms(conn);
                int occupiedToday = bookingDao.countOccupiedRoomsOnDate(conn, todayIso);
                double occupancyPct = totalActiveRooms == 0 ? 0.0 : (occupiedToday * 100.0) / totalActiveRooms;
                int checkIns = bookingDao.countCheckInsOnDate(conn, todayIso);
                int checkOuts = bookingDao.countCheckOutsOnDate(conn, todayIso);
                long monthRevenue = bookingDao.sumRevenueInCreatedRange(conn, monthStartIso, todayIso);
                int activeBookings = bookingDao.countActiveBookings(conn);
                return new DashboardStats(
                    occupancyPct,
                    occupiedToday,
                    totalActiveRooms,
                    checkIns,
                    checkOuts,
                    monthRevenue,
                    activeBookings
                );
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to compute dashboard statistics", e);
        }
    }

    public List<DailyRevenue> getDailyRevenueLast30Days(User actor) {
        AuditService.requireAdmin(actor);
        LocalDate end = DateUtil.today();
        LocalDate start = end.minusDays(29);
        try {
            List<DailyRevenue> raw = provider.inReadOnly(conn ->
                bookingDao.findDailyRevenue(conn, DateUtil.formatIso(start), DateUtil.formatIso(end))
            );
            Map<String, Long> byDay = new HashMap<>();
            for (DailyRevenue dr : raw) {
                byDay.put(dr.date(), dr.revenuePaise());
            }
            List<DailyRevenue> series = new ArrayList<>(30);
            for (int i = 0; i < 30; i++) {
                String dayIso = DateUtil.formatIso(start.plusDays(i));
                series.add(new DailyRevenue(dayIso, byDay.getOrDefault(dayIso, 0L)));
            }
            return series;
        } catch (SQLException e) {
            throw new ServiceException("Failed to load daily revenue chart data", e);
        }
    }

    public List<CategoryCount> getCategoryDistribution(User actor) {
        AuditService.requireAdmin(actor);
        try {
            return provider.inReadOnly(bookingDao::findBookingCountsByCategory);
        } catch (SQLException e) {
            throw new ServiceException("Failed to load category distribution", e);
        }
    }

    public List<BookingView> getBookingsForReport(User actor, LocalDate fromDate, LocalDate toDate) {
        AuditService.requireAdmin(actor);
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new ValidationException("End date cannot be before start date");
        }
        String fromIso = fromDate != null ? DateUtil.formatIso(fromDate) : null;
        String toIso = toDate != null ? DateUtil.formatIso(toDate) : null;
        try {
            return provider.inReadOnly(conn -> bookingDao.searchViews(conn, null, null, fromIso, toIso, null));
        } catch (SQLException e) {
            throw new ServiceException("Failed to load report bookings", e);
        }
    }

    public OccupancySummary getOccupancySummary(User actor) {
        DashboardStats stats = getDashboardStats(actor);
        return new OccupancySummary(
            stats.totalActiveRooms(),
            stats.occupiedRoomsToday(),
            stats.occupancyPercent(),
            stats.activeBookings()
        );
    }

    public Path exportBookingsExcel(User actor, LocalDate fromDate, LocalDate toDate, Path outputPath) {
        AuditService.requireAdmin(actor);
        List<BookingView> bookings = getBookingsForReport(actor, fromDate, toDate);
        try {
            ExcelExporter.exportBookingsReport(bookings, fromDate, toDate, outputPath);
            provider.inTransactionVoid(conn -> auditService.log(
                conn,
                actor,
                "EXPORT_REPORT",
                "REPORT",
                null,
                "Exported " + bookings.size() + " booking(s) to " + outputPath.getFileName()
            ));
            return outputPath;
        } catch (IOException e) {
            throw new ServiceException("Failed to write Excel report", e);
        } catch (SQLException e) {
            throw new ServiceException("Report exported, but failed to write audit log", e);
        }
    }
}