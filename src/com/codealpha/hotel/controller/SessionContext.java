package com.codealpha.hotel.controller;

import com.codealpha.hotel.model.User;

public class SessionContext {

    private volatile User currentUser;

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public void clear() {
        this.currentUser = null;
    }
}