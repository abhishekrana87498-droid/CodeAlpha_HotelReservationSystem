# CodeAlpha Hotel Reservation System

Role-based, offline-first Java 17 Swing + FlatLaf desktop application backed by SQLite (`data/hotel.db`).

## Windows Build & Run (`cmd.exe` + `lib/`)

### Compile & Run
```bat
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 --release 17 -cp "lib\*" -d out @sources.txt
java -cp "out;lib\*" com.codealpha.hotel.Main
```

### Run Automated Tests
```bat
if not exist out-test mkdir out-test
dir /s /b test\*.java > test-sources.txt
javac -encoding UTF-8 --release 17 -cp "out;lib\*" -d out-test @test-sources.txt
java -cp "out-test;out;lib\*" com.codealpha.hotel.TestRunner
```

See `MANUAL_TEST_CHECKLIST.md` for end-to-end verification steps.