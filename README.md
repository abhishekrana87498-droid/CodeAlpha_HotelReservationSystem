# CodeAlpha Hotel Reservation System

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Database](https://img.shields.io/badge/Database-SQLite%20(WAL)-003B57?logo=sqlite)
![UI](https://img.shields.io/badge/UI-Swing%20%2B%20FlatLaf%203.5-blue)
![Export](https://img.shields.io/badge/Export-Apache%20POI%20(.xlsx)-217346?logo=microsoftexcel)
![Offline](https://img.shields.io/badge/Mode-100%25%20Offline-success)

A role-based, database-backed **Hotel Reservation & Operations Platform** built with **Java 17 Swing + FlatLaf** and **SQLite (`data/hotel.db`)**. Designed with strict **MVC + Service + DAO** layering, transactional double-booking prevention, salted PBKDF2 authentication, and separate interfaces for **Guests** and **Hotel Administrators**.

---

## Highlights & Engineering Design

- **Zero Double-Booking Guarantee:** Booking creation runs in a single SQLite `BEGIN IMMEDIATE` transaction (`ConnectionProvider`) that re-checks date overlap before inserting.
- **Role-Based Access Control:** Registration creates `CUSTOMER` accounts only. Login routes `CUSTOMER` to `CustomerFrame` and `ADMIN` to `AdminFrame`, with service-layer authorization checks on every call.
- **Security Hygiene:** `PBKDF2WithHmacSHA256` (65,536 iterations) with per-user salts, constant-time hash comparison, 5-attempt / 2-minute login lockout, first-run generated admin OTP with forced password change, and Luhn-validated card checkout storing only the last 4 digits.
- **Exact Money & Dates:** Amounts stored in integer **paise** (`long`, no floating point) and dates as ISO `yyyy-MM-dd`.
- **Audit & Migrations:** Idempotent `schema_version` migrations on startup, `PRAGMA foreign_keys = ON`, and full `audit_log` tracking.

---

## Two Distinct Interfaces

### 1. Customer Portal (`CustomerFrame`) - Terracotta & Cream Hospitality UI
- **Home:** Greeting, live clock, animated count-up stats, upcoming stay card, quick room search.
- **Browse & Book:** Popup calendar `DatePickerField`, category chips, hover-lift room tiles, live total, Card (Luhn) / UPI / Pay-at-Hotel checkout, animated checkmark, and receipt preview.
- **My Bookings:** Colored status badges, cancellation with refund status, single-booking `.xlsx` receipt, and combined **Export All My Bookings (.xlsx)**.
- **Profile:** Edit personal details and change password.

### 2. Admin Console (`AdminFrame`) - Deep Slate & Cool Teal Operations UI
- **Dashboard:** Animated KPI cards + Java2D animated 30-day revenue bar chart and room category donut chart.
- **Rooms & Pricing:** Full CRUD with validation (rooms with bookings can only be deactivated, not deleted).
- **All Bookings:** Search, filter (status/room/dates), Check-In, Check-Out, Guest Cancel, and **Export All to Excel (.xlsx)**.
- **Customers:** Search, activate/deactivate accounts, view booking history.
- **Reports & Audit Log:** Date-range occupancy/revenue `.xlsx` export with total rooms booked & payment breakdown, plus filterable audit trail.
---

## Architecture & Project Structure

~~~text
View (Swing EDT) --> Controller (SwingWorkerRunner) --> Service (Validation, AuthZ, Tx) --> DAO (PreparedStatement) --> SQLite
~~~

~~~text
CodeAlpha_HotelReservationSystem/
|-- data/                              # SQLite DB (hotel.db) & app.log [gitignored]
|-- exports/                           # Default .xlsx export directory [gitignored]
|-- lib/                               # Offline JARs (sqlite-jdbc, flatlaf, poi-ooxml, slf4j)
|-- pom.xml                            # Optional Maven build descriptor
|-- MANUAL_TEST_CHECKLIST.md           # End-to-end verification checklist
|-- src/com/codealpha/hotel/
|   |-- Main.java                      # Bootstrapper, migrations, seeding & role router
|   |-- config/                        # AppConfig, ConnectionProvider, DatabaseMigrator, DataSeeder
|   |-- model/                         # Java 17 records & domain enums
|   |-- dao/                           # DAO interfaces + sqlite/ implementations
|   |-- service/                       # Auth, Room, Booking, Customer, Report, Audit services
|   |-- controller/                    # SessionContext, Auth, Customer, Admin controllers
|   |-- util/                          # PasswordHasher, LuhnValidator, InputValidator, MoneyUtil, DateUtil, ExcelExporter, AppLogger
|   +-- view/                          # common/, customer/, admin/ Swing UIs
+-- test/com/codealpha/hotel/          # Zero-dependency unit & concurrency tests (10 tests)
~~~

---

## Build, Run & Test (Windows)

### PowerShell (`javac` + `lib/`)
~~~powershell
git clone https://github.com/abhishekrana87498-droid/CodeAlpha_HotelReservationSystem.git
cd CodeAlpha_HotelReservationSystem

(Get-ChildItem -Recurse -Filter *.java src).FullName | Set-Content sources.txt -Encoding ASCII
javac -encoding UTF-8 --release 17 -cp "lib/*" -d out "@sources.txt"
java -cp "out;lib/*" com.codealpha.hotel.Main
~~~

### Command Prompt (`cmd.exe` + `lib/`)
~~~bat
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 --release 17 -cp "lib\*" -d out @sources.txt
java -cp "out;lib\*" com.codealpha.hotel.Main
~~~

### Automated Tests (10 Passed)
~~~powershell
(Get-ChildItem -Recurse -Filter *.java test).FullName | Set-Content test-sources.txt -Encoding ASCII
javac -encoding UTF-8 --release 17 -cp "out;lib/*" -d out-test "@test-sources.txt"
java -cp "out-test;out;lib/*" com.codealpha.hotel.TestRunner
~~~

On first launch, check the console for the generated one-time password for `admin` (you will be prompted to set a permanent password on first login). See [MANUAL_TEST_CHECKLIST.md](MANUAL_TEST_CHECKLIST.md) for QA steps.