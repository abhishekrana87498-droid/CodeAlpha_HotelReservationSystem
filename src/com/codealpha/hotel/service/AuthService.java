package com.codealpha.hotel.service;

import com.codealpha.hotel.config.AppConfig;
import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.dao.UserDao;
import com.codealpha.hotel.model.Role;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.InputValidator;
import com.codealpha.hotel.util.PasswordHasher;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

public class AuthService {

    private final ConnectionProvider provider;
    private final UserDao userDao;
    private final AuditService auditService;

    private record LoginOutcome(User user, String errorMessage) {
    }

    public AuthService(ConnectionProvider provider, UserDao userDao, AuditService auditService) {
        this.provider = provider;
        this.userDao = userDao;
        this.auditService = auditService;
    }

    public User registerCustomer(
        String username,
        String fullName,
        String email,
        String phone,
        char[] password
    ) {
        String validUsername;
        String validName;
        String validEmail;
        String validPhone;
        try {
            validUsername = InputValidator.requireUsername(username);
            validName = InputValidator.requireFullName(fullName);
            validEmail = InputValidator.requireEmail(email);
            validPhone = InputValidator.requirePhone(phone);
            InputValidator.requireStrongPassword(password);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage(), ex);
        }

        PasswordHasher.HashedPassword hashed = PasswordHasher.hash(password);
        try {
            return provider.inTransaction(conn -> {
                if (userDao.findByUsername(conn, validUsername).isPresent()) {
                    throw new ValidationException("Username '" + validUsername + "' is already taken");
                }
                User newUser = new User(
                    0L,
                    validUsername,
                    validName,
                    validEmail,
                    validPhone,
                    Role.CUSTOMER,
                    hashed.hashBase64(),
                    hashed.saltBase64(),
                    true,
                    false,
                    0,
                    null,
                    DateUtil.nowIso()
                );
                long id = userDao.insert(conn, newUser);
                User created = userDao.findById(conn, id)
                    .orElseThrow(() -> new ServiceException("Registered user could not be loaded"));
                auditService.log(conn, created, "REGISTER", "USER", id, "Customer registered: " + validUsername);
                return created;
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to register customer", e);
        }
    }

    public User login(String username, char[] password) {
        String normalized = InputValidator.safeTrim(username).toLowerCase();
        if (normalized.isEmpty() || password == null || password.length == 0) {
            throw new ValidationException("Username and password are required");
        }

        LoginOutcome outcome;
        try {
            outcome = provider.inTransaction(conn -> {
                Optional<User> opt = userDao.findByUsername(conn, normalized);
                if (opt.isEmpty()) {
                    return new LoginOutcome(null, "Invalid username or password");
                }

                User user = opt.get();
                if (!user.active()) {
                    auditService.log(conn, user, "LOGIN_BLOCKED", "USER", user.id(), "Deactivated account login attempt");
                    return new LoginOutcome(null, "Your account has been deactivated. Contact an administrator.");
                }

                LocalDateTime now = LocalDateTime.now();
                if (user.lockedUntil() != null && !user.lockedUntil().isBlank()) {
                    LocalDateTime lockExpiry = DateUtil.parseIsoDateTime(user.lockedUntil());
                    if (now.isBefore(lockExpiry)) {
                        long secondsLeft = Math.max(1L, Duration.between(now, lockExpiry).getSeconds());
                        return new LoginOutcome(
                            null,
                            "Account temporarily locked due to failed attempts. Try again in " + secondsLeft + " seconds."
                        );
                    }
                }

                boolean verified = PasswordHasher.verify(password, user.passwordHash(), user.salt());
                if (!verified) {
                    int nextAttempts = user.failedAttempts() + 1;
                    if (nextAttempts >= AppConfig.MAX_LOGIN_ATTEMPTS) {
                        String lockedUntil = now.plusMinutes(AppConfig.LOCKOUT_MINUTES).format(DateUtil.ISO_DATE_TIME);
                        userDao.updateLoginFailure(conn, user.id(), 0, lockedUntil);
                        auditService.log(
                            conn,
                            user,
                            "LOGIN_LOCKED",
                            "USER",
                            user.id(),
                            "Account locked for " + AppConfig.LOCKOUT_MINUTES + " minutes after failed attempts"
                        );
                        return new LoginOutcome(
                            null,
                            "Too many failed attempts. Account locked for " + AppConfig.LOCKOUT_MINUTES + " minutes."
                        );
                    } else {
                        userDao.updateLoginFailure(conn, user.id(), nextAttempts, null);
                        auditService.log(
                            conn,
                            user,
                            "LOGIN_FAILED",
                            "USER",
                            user.id(),
                            "Failed login attempt " + nextAttempts + " of " + AppConfig.MAX_LOGIN_ATTEMPTS
                        );
                        int remaining = AppConfig.MAX_LOGIN_ATTEMPTS - nextAttempts;
                        return new LoginOutcome(
                            null,
                            "Invalid username or password (" + remaining + " attempt(s) remaining)"
                        );
                    }
                }

                userDao.resetLoginFailure(conn, user.id());
                User fresh = userDao.findById(conn, user.id()).orElse(user);
                auditService.log(conn, fresh, "LOGIN_SUCCESS", "USER", fresh.id(), "Signed in as " + fresh.role());
                return new LoginOutcome(fresh, null);
            });
        } catch (SQLException e) {
            throw new ServiceException("Authentication failed due to a database error", e);
        }

        if (outcome.errorMessage() != null) {
            throw new ValidationException(outcome.errorMessage());
        }
        return outcome.user();
    }

    public User changePassword(User actor, char[] currentPassword, char[] newPassword) {
        AuditService.requireAuthenticated(actor);
        if (currentPassword == null || currentPassword.length == 0) {
            throw new ValidationException("Current password is required");
        }
        try {
            InputValidator.requireStrongPassword(newPassword);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage(), ex);
        }

        try {
            return provider.inTransaction(conn -> {
                User current = userDao.findById(conn, actor.id())
                    .orElseThrow(() -> new ValidationException("User account not found"));
                if (!PasswordHasher.verify(currentPassword, current.passwordHash(), current.salt())) {
                    throw new ValidationException("Current password is incorrect");
                }
                if (PasswordHasher.verify(newPassword, current.passwordHash(), current.salt())) {
                    throw new ValidationException("New password must be different from your current password");
                }

                PasswordHasher.HashedPassword hashed = PasswordHasher.hash(newPassword);
                userDao.updatePassword(conn, current.id(), hashed.hashBase64(), hashed.saltBase64(), false);
                auditService.log(conn, current, "CHANGE_PASSWORD", "USER", current.id(), "Password updated");
                return userDao.findById(conn, current.id())
                    .orElseThrow(() -> new ServiceException("Failed to reload updated user"));
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to update password", e);
        }
    }
}