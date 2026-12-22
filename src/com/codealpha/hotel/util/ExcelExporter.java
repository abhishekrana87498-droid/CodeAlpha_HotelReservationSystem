package com.codealpha.hotel.util;

import com.codealpha.hotel.config.AppConfig;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public final class ExcelExporter {

    private ExcelExporter() {
    }

    public static void exportBookingsReport(
        List<BookingView> bookings,
        LocalDate fromDate,
        LocalDate toDate,
        Path outputPath
    ) throws IOException {
        ensureParent(outputPath);
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Bookings Report");

            CellStyle titleStyle = createTitleStyle(wb);
            CellStyle subtitleStyle = createSubtitleStyle(wb);
            CellStyle headerStyle = createHeaderStyle(wb);
            CellStyle bodyStyle = createBodyStyle(wb);
            CellStyle moneyStyle = createMoneyStyle(wb);

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(AppConfig.APP_NAME + " - Bookings & Revenue Report");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 10));

            Row subRow = sheet.createRow(1);
            Cell subCell = subRow.createCell(0);
            String rangeText = (fromDate != null && toDate != null)
                ? "Period: " + fromDate + " to " + toDate
                : "Period: All Dates";
            subCell.setCellValue(rangeText + "   |   Generated: " + DateUtil.nowIso());
            subCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 10));

            String[] headers = {
                "Booking Code", "Guest Name", "Email", "Phone",
                "Room", "Category", "Check-In", "Check-Out",
                "Nights", "Amount (INR)", "Status"
            };

            Row headerRow = sheet.createRow(3);
            headerRow.setHeightInPoints(24);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 4;
            long totalRevenuePaise = 0;
            for (BookingView bv : bookings) {
                Row row = sheet.createRow(rowIdx++);
                setTextCell(row, 0, bv.bookingCode(), bodyStyle);
                setTextCell(row, 1, bv.customerName(), bodyStyle);
                setTextCell(row, 2, bv.customerEmail(), bodyStyle);
                setTextCell(row, 3, bv.customerPhone(), bodyStyle);
                setTextCell(row, 4, bv.roomNumber(), bodyStyle);
                setTextCell(row, 5, bv.roomCategory(), bodyStyle);
                setTextCell(row, 6, bv.checkIn(), bodyStyle);
                setTextCell(row, 7, bv.checkOut(), bodyStyle);

                Cell nightsCell = row.createCell(8);
                nightsCell.setCellValue(bv.nights());
                nightsCell.setCellStyle(bodyStyle);

                Cell amountCell = row.createCell(9);
                amountCell.setCellValue(bv.amount() / 100.0);
                amountCell.setCellStyle(moneyStyle);

                setTextCell(row, 10, bv.status().name(), bodyStyle);

                if (bv.status() != BookingStatus.CANCELLED) {
                    totalRevenuePaise += bv.amount();
                }
            }

            Row totalRow = sheet.createRow(rowIdx + 1);
            Cell totalLabel = totalRow.createCell(8);
            totalLabel.setCellValue("Total Active Revenue:");
            totalLabel.setCellStyle(headerStyle);

            Cell totalVal = totalRow.createCell(9);
            totalVal.setCellValue(totalRevenuePaise / 100.0);
            totalVal.setCellStyle(moneyStyle);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 600, 12000));
            }

            try (OutputStream out = Files.newOutputStream(outputPath)) {
                wb.write(out);
            }
        }
    }

    public static void exportBookingReceipt(BookingView booking, Path outputPath) throws IOException {
        ensureParent(outputPath);
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Booking Receipt");

            CellStyle titleStyle = createTitleStyle(wb);
            CellStyle keyStyle = createHeaderStyle(wb);
            CellStyle valStyle = createBodyStyle(wb);
            CellStyle moneyStyle = createMoneyStyle(wb);

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(AppConfig.APP_NAME + " - Official Booking Receipt");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 1));

            Object[][] rows = {
                {"Booking Code", booking.bookingCode()},
                {"Booking Status", booking.status().name()},
                {"Guest Name", booking.customerName()},
                {"Email", booking.customerEmail()},
                {"Phone", booking.customerPhone()},
                {"Room Number", booking.roomNumber() + " (Floor " + booking.roomFloor() + ")"},
                {"Room Category", booking.roomCategory()},
                {"Check-In Date", booking.checkIn()},
                {"Check-Out Date", booking.checkOut()},
                {"Nights", String.valueOf(booking.nights())},
                {"Rate / Night", MoneyUtil.formatPaise(booking.pricePerNight())},
                {"Payment Method", booking.paymentMethod().displayName()},
                {"Payment Reference", booking.maskedReference()},
                {"Payment Status", booking.paymentStatus().name()},
                {"Booked On", booking.createdAt()},
                {"Total Amount", booking.amount() / 100.0}
            };

            int rowIdx = 2;
            for (Object[] entry : rows) {
                Row row = sheet.createRow(rowIdx++);
                Cell kCell = row.createCell(0);
                kCell.setCellValue(String.valueOf(entry[0]));
                kCell.setCellStyle(keyStyle);

                Cell vCell = row.createCell(1);
                if (entry[1] instanceof Double amountVal) {
                    vCell.setCellValue(amountVal);
                    vCell.setCellStyle(moneyStyle);
                } else {
                    vCell.setCellValue(String.valueOf(entry[1]));
                    vCell.setCellStyle(valStyle);
                }
            }

            sheet.setColumnWidth(0, 6500);
            sheet.setColumnWidth(1, 10500);

            try (OutputStream out = Files.newOutputStream(outputPath)) {
                wb.write(out);
            }
        }
    }

    private static void ensureParent(Path outputPath) throws IOException {
        Path parent = outputPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private static void setTextCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private static CellStyle createTitleStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.DARK_TEAL.getIndex());
        style.setFont(font);
        return style;
    }

    private static CellStyle createSubtitleStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setItalic(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setFont(font);
        return style;
    }

    private static CellStyle createHeaderStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private static CellStyle createBodyStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private static CellStyle createMoneyStyle(XSSFWorkbook wb) {
        CellStyle style = createBodyStyle(wb);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        return style;
    }
}