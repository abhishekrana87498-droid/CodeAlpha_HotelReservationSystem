package com.codealpha.hotel.view;

import com.codealpha.hotel.service.AuthService;
import java.awt.*;
import java.io.IOException;
import javax.swing.*;

public class LoginDialog extends JDialog {
    private final JTextField user = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private final AuthService auth;
    private boolean signedIn;

    public LoginDialog(AuthService auth) {
        super((Frame) null, "Sign in", true);
        this.auth = auth;
        JLabel title = new JLabel("Welcome back.");
        title.setFont(new Font("Georgia", Font.PLAIN, 30));
        title.setForeground(Color.WHITE);
        JPanel banner = new Animations.Banner();
        banner.add(title);

        JButton login = new JButton("Sign in"), create = new JButton("Create account");
        login.putClientProperty("FlatLaf.style", "background: #B84E2C; foreground: #FFFFFF");
        login.addActionListener(e -> submit(false));
        create.addActionListener(e -> submit(true));

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.add(new JLabel("Username"));
        form.add(user);
        form.add(new JLabel("Password"));
        form.add(password);
        form.add(login);
        form.add(create);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        root.add(banner, BorderLayout.NORTH);
        root.add(form);
        setContentPane(root);
        getRootPane().setDefaultButton(login);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void submit(boolean register) {
        String name = user.getText().trim();
        char[] secret = password.getPassword();
        try {
            if (register) auth.register(name, secret);
            if (auth.login(name, secret)) {
                signedIn = true;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Wrong username or password");
            }
        } catch (IllegalArgumentException | IOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    /** Shows the dialog and waits; false if the user closed it. */
    public boolean showLogin() {
        setVisible(true);
        return signedIn;
    }
}
