package com.codealpha.hotel.view.common;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class PageTransition extends JPanel {

    private final CardLayout cardLayout = new CardLayout();
    private final Map<String, Component> pages = new HashMap<>();
    private String currentKey;
    private BufferedImage previousSnapshot;
    private float animProgress = 1f;
    private Timer timer;

    public PageTransition() {
        setLayout(cardLayout);
        setOpaque(false);
    }

    public void addPage(String key, Component component) {
        pages.put(key, component);
        add(component, key);
        if (currentKey == null) {
            currentKey = key;
        }
    }

    public void showPage(String key) {
        if (!pages.containsKey(key)) {
            throw new IllegalArgumentException("Unknown page key: " + key);
        }
        if (key.equals(currentKey)) {
            return;
        }

        if (getWidth() > 0 && getHeight() > 0 && currentKey != null) {
            previousSnapshot = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = previousSnapshot.createGraphics();
            paint(g2);
            g2.dispose();
        } else {
            previousSnapshot = null;
        }

        currentKey = key;
        cardLayout.show(this, key);

        if (previousSnapshot == null) {
            animProgress = 1f;
            repaint();
            return;
        }

        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        animProgress = 0f;
        long start = System.currentTimeMillis();
        timer = new Timer(16, e -> {
            float raw = Math.min(1f, (System.currentTimeMillis() - start) / 210f);
            animProgress = 1f - (float) Math.pow(1f - raw, 3);
            repaint();
            if (raw >= 1f) {
                previousSnapshot = null;
                timer.stop();
            }
        });
        timer.start();
    }

    @Override
    public void paint(Graphics g) {
        if (previousSnapshot != null && animProgress < 1f) {
            Graphics2D g2 = (Graphics2D) g.create();
            int slideX = Math.round((1f - animProgress) * 18f);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f - animProgress));
            g2.drawImage(previousSnapshot, -slideX, 0, null);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, animProgress));
            g2.translate(slideX, 0);
            super.paint(g2);
            g2.dispose();
            return;
        }
        super.paint(g);
    }
}