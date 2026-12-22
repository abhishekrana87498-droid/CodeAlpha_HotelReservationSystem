package com.codealpha.hotel.view.common;

import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;

public final class Toast extends JPanel {

    public enum Type {
        SUCCESS(new Color(0x065F46), new Color(0x10B981)),
        INFO(new Color(0x1E3A8A), new Color(0x3B82F6)),
        WARNING(new Color(0x92400E), new Color(0xF59E0B)),
        ERROR(new Color(0x991B1B), new Color(0xEF4444));

        final Color bg;
        final Color accent;

        Type(Color bg, Color accent) {
            this.bg = bg;
            this.accent = accent;
        }
    }

    private final Type type;
    private float alpha = 0f;
    private float slideOffset = 28f;

    private Toast(String message, Type type) {
        this.type = type;
        setOpaque(false);
        setLayout(new BorderLayout(10, 0));

        JPanel accentBar = new JPanel();
        accentBar.setPreferredSize(new Dimension(5, 10));
        accentBar.setBackground(type.accent);
        add(accentBar, BorderLayout.WEST);

        JLabel label = new JLabel("<html><body style='width:270px'>" + escapeHtml(message) + "</body></html>");
        label.setForeground(Color.WHITE);
        label.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        label.setBorder(javax.swing.BorderFactory.createEmptyBorder(11, 6, 11, 16));
        add(label, BorderLayout.CENTER);
    }

    public static void show(Component anchor, String message, Type type) {
        if (anchor == null) {
            return;
        }
        Runnable task = () -> {
            Window window = anchor instanceof Window w ? w : SwingUtilities.getWindowAncestor(anchor);
            if (!(window instanceof RootPaneContainer container)) {
                return;
            }
            JLayeredPane layeredPane = container.getLayeredPane();
            Toast toast = new Toast(message, type);
            Dimension pref = toast.getPreferredSize();
            int width = Math.max(290, Math.min(380, pref.width));
            int height = Math.max(46, pref.height);

            int targetX = Math.max(16, layeredPane.getWidth() - width - 24);
            int targetY = Math.max(16, layeredPane.getHeight() - height - 24);
            toast.setBounds(targetX, targetY, width, height);
            layeredPane.add(toast, JLayeredPane.POPUP_LAYER);
            layeredPane.moveToFront(toast);

            toast.animateInAndDismiss(layeredPane, targetX, targetY, width, height);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    private void animateInAndDismiss(JLayeredPane pane, int baseX, int baseY, int w, int h) {
        long startIn = System.currentTimeMillis();
        Timer inTimer = new Timer(16, null);
        inTimer.addActionListener(e -> {
            float t = Math.min(1f, (System.currentTimeMillis() - startIn) / 180f);
            float eased = 1f - (float) Math.pow(1f - t, 3);
            alpha = eased;
            slideOffset = (1f - eased) * 28f;
            setBounds(Math.round(baseX + slideOffset), baseY, w, h);
            repaint();
            if (t >= 1f) {
                inTimer.stop();
                scheduleFadeOut(pane);
            }
        });
        inTimer.start();
    }

    private void scheduleFadeOut(JLayeredPane pane) {
        Timer hold = new Timer(3200, ev -> {
            long startOut = System.currentTimeMillis();
            Timer outTimer = new Timer(16, null);
            outTimer.addActionListener(e -> {
                float t = Math.min(1f, (System.currentTimeMillis() - startOut) / 220f);
                alpha = 1f - t;
                repaint();
                if (t >= 1f) {
                    outTimer.stop();
                    pane.remove(this);
                    pane.repaint();
                }
            });
            outTimer.start();
        });
        hold.setRepeats(false);
        hold.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        g2.setColor(new Color(0, 0, 0, 45));
        g2.fillRoundRect(2, 3, getWidth() - 4, getHeight() - 4, 12, 12);
        g2.setColor(type.bg);
        g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 3, 12, 12);
        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    public void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        super.paintChildren(g2);
        g2.dispose();
    }

    private static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}