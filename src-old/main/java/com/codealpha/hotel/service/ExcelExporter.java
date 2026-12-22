package com.codealpha.hotel.service;

import com.codealpha.hotel.model.Booking;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.temporal.ChronoUnit;
import java.util.zip.*;

/** Writes every booking to a real .xlsx workbook using only the JDK. */
public final class ExcelExporter {
    public static final Path FILE = Path.of("data", "HotelBookings.xlsx");
    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";
    private static final String NS = "http://schemas.openxmlformats.org/";
    private static final String TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.";

    private ExcelExporter() { }

    public static void export(HotelService service) throws IOException {
        StringBuilder rows = new StringBuilder();
        row(rows, 1, "Booking ID", "Guest Name", "Phone", "Room", "Category", "Check-in",
                "Check-out", "Nights", "Amount (Rs.)", "Payment", "Status");
        for (Booking b : service.bookings()) {
            row(rows, 0, b.id(), b.guest(), b.phone(), b.room(), service.room(b.room()).type().label,
                    b.checkIn(), b.checkOut(), ChronoUnit.DAYS.between(b.checkIn(), b.checkOut()),
                    b.amount(), b.payment(), b.status());
        }
        Files.createDirectories(FILE.getParent());
        Path tmp = FILE.resolveSibling("export.tmp");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(tmp))) {
            add(zip, "[Content_Types].xml", "<Types xmlns=\"" + NS + "package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + part("workbook", "sheet.main") + part("styles", "styles")
                    + part("worksheets/sheet1", "worksheet") + "</Types>");
            add(zip, "_rels/.rels", rels(rel(1, "officeDocument", "xl/workbook.xml")));
            add(zip, "xl/workbook.xml", "<workbook xmlns=\"" + NS + "spreadsheetml/2006/main\" xmlns:r=\""
                    + NS + "officeDocument/2006/relationships\"><sheets>"
                    + "<sheet name=\"Guest Bookings\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            add(zip, "xl/_rels/workbook.xml.rels", rels(rel(1, "worksheet", "worksheets/sheet1.xml")
                    + rel(2, "styles", "styles.xml")));
            add(zip, "xl/styles.xml", "<styleSheet xmlns=\"" + NS + "spreadsheetml/2006/main\">"
                    + "<fonts count=\"2\"><font/><font><b/></font></fonts>"
                    + "<fills count=\"2\"><fill/><fill><patternFill patternType=\"gray125\"/></fill></fills>"
                    + "<borders count=\"1\"><border/></borders><cellStyleXfs count=\"1\"><xf/></cellStyleXfs>"
                    + "<cellXfs count=\"2\"><xf/><xf fontId=\"1\" applyFont=\"1\"/></cellXfs></styleSheet>");
            add(zip, "xl/worksheets/sheet1.xml", "<worksheet xmlns=\"" + NS + "spreadsheetml/2006/main\">"
                    + "<cols><col min=\"1\" max=\"11\" width=\"18\" customWidth=\"1\"/></cols><sheetData>"
                    + rows + "</sheetData></worksheet>");
        }
        Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void row(StringBuilder out, int style, Object... cells) {
        out.append("<row>");
        for (Object c : cells) {
            if (c instanceof Number) out.append("<c><v>").append(c).append("</v></c>");
            else out.append("<c t=\"inlineStr\" s=\"").append(style).append("\"><is><t>")
                    .append(c.toString().replace("&", "&amp;").replace("<", "&lt;"))
                    .append("</t></is></c>");
        }
        out.append("</row>");
    }

    private static String part(String name, String kind) {
        return "<Override PartName=\"/xl/" + name + ".xml\" ContentType=\"" + TYPE + kind + "+xml\"/>";
    }

    private static String rel(int id, String type, String target) {
        return "<Relationship Id=\"rId" + id + "\" Type=\"" + NS + "officeDocument/2006/relationships/"
                + type + "\" Target=\"" + target + "\"/>";
    }

    private static String rels(String body) {
        return "<Relationships xmlns=\"" + NS + "package/2006/relationships\">" + body + "</Relationships>";
    }

    private static void add(ZipOutputStream zip, String name, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write((XML + xml).getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
