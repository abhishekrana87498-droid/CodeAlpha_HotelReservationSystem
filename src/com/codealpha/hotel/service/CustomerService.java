package com.codealpha.hotel.service;

import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.dao.UserDao;
import com.codealpha.hotel.model.Role;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.InputValidator;

import java.sql.SQLException;
import java.util.List;

public class CustomerService {

    private final ConnectionProvider provider;
    private final UserDao userDao;
    private final AuditService auditService;

    public CustomerService(ConnectionProvider provider, UserDao userDao, AuditService auditService) {
        this.provider = provider;
        this.userDao = userDao;
        this.auditService = auditService;
    }

    public User updateOwnProfile(User actor, String fullName, String email, String phone) {
        AuditService.requireAuthenticated(actor);
        String validName;
        String validEmail;
        String validPhone;
        try {
            validName = InputValidator.requireFullName(fullName);
            validEmail = InputValidator.requireEmail(email);
            validPhone = InputValidator.requirePhone(phone);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage(), ex);
        }

        try {
            return provider.inTransaction(conn -> {
                userDao.updateProfile(conn, actor.id(), validName, validEmail, validPhone);
                auditService.log(conn, actor, "UPDATE_PROFILE", "USER", actor.id(), "Profile updated");
                return userDao.findById(conn, actor.id())
                    .orElseThrow(() -> new ServiceException("Failed to reload updated profile"));
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to update profile", e);
        }
    }

    public List<User> listCustomers(User actor, String searchQuery) {
        AuditService.requireAdmin(actor);
        try {
            return provider.inReadOnly(conn -> userDao.findCustomers(conn, searchQuery));
        } catch (SQLException e) {
            throw new ServiceException("Failed to load customers", e);
        }
    }

    public void setCustomerActive(User actor, long customerId, boolean active) {
        AuditService.requireAdmin(actor);
        try {
            provider.inTransactionVoid(conn -> {
                User target = userDao.findById(conn, customerId)
                    .orElseThrow(() -> new ValidationException("Customer not found"));
                if (target.role() != Role.CUSTOMER) {
                    throw new ValidationException("Only customer accounts can be toggled from this screen");
                }
                userDao.setActive(conn, customerId, active);
                auditService.log(
                    conn,
                    actor,
                    active ? "ACTIVATE_CUSTOMER" : "DEACTIVATE_CUSTOMER",
                    "USER",
                    customerId,
                    (active ? "Activated" : "Deactivated") + " customer " + target.username()
                );
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to update customer status", e);
        }
    }
}