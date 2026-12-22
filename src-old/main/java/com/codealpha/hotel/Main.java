package com.codealpha.hotel;

import com.codealpha.hotel.controller.HotelController;
import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.service.HotelService;
import com.codealpha.hotel.view.MainView;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            com.formdev.flatlaf.FlatLaf.setGlobalExtraDefaults(java.util.Map.of(
                    "@background", "#FBF5EE", "@foreground", "#3B241C", "@accentColor", "#B84E2C",
                    "Button.arc", "999", "Component.arc", "16", "TextComponent.arc", "16"));
            FlatLightLaf.setup();
            try {
                if (!new com.codealpha.hotel.view.LoginDialog(
                        new com.codealpha.hotel.service.AuthService()).showLogin()) return;
                HotelService service = new HotelService(new BookingDao());
                MainView view = new MainView();
                new HotelController(service, view);
                view.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Could not start: " + e.getMessage());
            }
        });
    }
}
