# Manual Verification Checklist

1. **First-Run Admin Seeding & Forced Password Change:** Delete `data/` (if testing fresh), run `Main`, copy the console one-time password for `admin`, sign in, verify `ForcePasswordChangeDialog` requires a strong new password before entering `AdminFrame`.
2. **Role Separation:** Register a customer from the Sign-In screen -> verify login opens `CustomerFrame` (terracotta & cream) while `admin` opens `AdminFrame` (slate & teal).
3. **Double-Booking Prevention:** Book Room 101 for `today+5`..`today+8`; verify overlapping searches exclude Room 101 and adjacent `today+8`..`today+10` includes it. Run `TestRunner` to verify multi-threaded simultaneous booking serialization.
4. **Cancellation & Refund Semantics:** Cancel a Card/UPI booking (status -> `CANCELLED`, payment -> `REFUNDED`) and a Pay-at-Hotel booking (payment stays `PENDING`). Test Admin Check-In and Check-Out (`PAY_AT_HOTEL` -> `PAID`).
5. **Login Lockout:** Enter wrong password 5 times -> confirm 2-minute lockout blocks even the correct password until expiry.
6. **Room Delete vs. Deactivate:** Confirm a room with bookings cannot be deleted (only deactivated), while a brand-new unused room can be deleted.
7. **Excel Export & Audit Log:** Export both a customer `.xlsx` receipt and an admin `.xlsx` report, and verify entries in Admin Audit Log.