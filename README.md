# CodeAlpha Hotel Reservation System
A Java Swing desktop app built during my CodeAlpha Java Programming Internship.

## Features
- Search rooms by date and category (Standard, Deluxe, Suite)
- Date-overlap checks that prevent double booking
- Simulated card (Luhn check), UPI and pay-at-hotel payments
- Cancel reservations; view and save receipts
- Live dashboard cards, sortable and filterable tables, light/dark theme
- CSV persistence in `data/bookings.csv`

## Tech Stack
Java 17, Swing, FlatLaf, Maven, MVC

## Run
```bash
mvn clean package
java -jar target/hotel-reservation-1.0.0.jar
```
Test card: `4111111111111111` (never enter a real card).

## Screenshots
Add screenshots of the booking screen, receipt and dark mode here.
