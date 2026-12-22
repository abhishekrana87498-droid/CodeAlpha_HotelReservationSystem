package com.codealpha.hotel.controller;

import com.codealpha.hotel.model.User;
import com.codealpha.hotel.service.AuthService;

public class AuthController {

    private final SessionContext session;
    private final AuthService authService;

    public AuthController(SessionContext session, AuthService authService) {
        this.session = session;
        this.authService = authService;
    }

    public User login(String username, char[] password) {
        User user = authService.login(username, password);
        session.setCurrentUser(user);
        return user;
    }

    public User registerCustomer(String username, String fullName, String email, String phone, char[] password) {
        return authService.registerCustomer(username, fullName, email, phone, password);
    }

    public User changePassword(char[] currentPassword, char[] newPassword) {
        User updated = authService.changePassword(session.getCurrentUser(), currentPassword, newPassword);
        session.setCurrentUser(updated);
        return updated;
    }

    public User getCurrentUser() {
        return session.getCurrentUser();
    }

    public void logout() {
        session.clear();
    }
}