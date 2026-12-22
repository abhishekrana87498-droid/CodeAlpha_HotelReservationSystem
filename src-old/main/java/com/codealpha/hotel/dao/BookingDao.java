package com.codealpha.hotel.dao;

import com.codealpha.hotel.model.Booking;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** CSV persistence. Input validation guarantees that no field contains a comma. */
public class BookingDao {
    private final Path file = Path.of("data", "bookings.csv");

    public List<Booking> load() throws IOException {
        List<Booking> list = new ArrayList<>();
        if (Files.notExists(file)) return list;
        for (String line : Files.readAllLines(file)) {
            try {
                String[] f = line.split(",", -1);
                list.add(new Booking(f[0], Integer.parseInt(f[1]), f[2], f[3], LocalDate.parse(f[4]),
                        LocalDate.parse(f[5]), Long.parseLong(f[6]), f[7], Boolean.parseBoolean(f[8])));
            } catch (RuntimeException e) {
                throw new IOException("Corrupted line in " + file + ": " + line, e);
            }
        }
        return list;
    }

    /** Writes to a temp file first so a failed save cannot wipe existing data. */
    public void save(List<Booking> list) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling("bookings.tmp");
        Files.write(tmp, list.stream().map(b -> String.join(",", b.id(), "" + b.room(), b.guest(),
                b.phone(), "" + b.checkIn(), "" + b.checkOut(), "" + b.amount(), b.payment(),
                "" + b.cancelled())).toList());
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
