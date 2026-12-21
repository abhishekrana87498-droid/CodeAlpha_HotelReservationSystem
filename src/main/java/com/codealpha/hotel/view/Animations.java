package com.codealpha.hotel.view;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.table.*;

/** Lightweight Swing animations. All timers run on the UI thread. */
public final class Animations {
    private static final Color BLUE = new Color(0xB84E2C), PURPLE = new Color(0x7B4DFF);

    private Animations() { }

    /** Counts a number label up (or down) to its new value. */
    public static void countUp(JLabel label, long target) {
        if (label.getClientProperty("timer") instanceof Timer old) old.stop();
        long from = label.getClientProperty("value") instanceof Long n ? n : 0;
        int[] step = {0};
        Timer t = new Timer(20, null);
        t.addActionListener(e -> {
            double p = ++step[0] / 40.0;
            double ease = 1 - Math.pow(1 - p, 3);
            long now = from + Math.round((target - from) * ease);
            label.putClientProperty("value", now);
            label.setText(String.format("%,d", now));
            if (step[0] >= 40) t.stop();
        });
        label.putClientProperty("timer", t);
        t.start();
    }

    /** Header with a flowing gradient. */
    static class Banner extends JPanel {
        private double phase;

        Banner() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
            new Timer(40, e -> { phase += 0.03; repaint(); }).start();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float x = (float) (Math.sin(phase) * getWidth() / 2);
            g2.setPaint(new GradientPaint(x, 0, BLUE, x + getWidth() / 2f, getHeight(), PURPLE, true));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2.dispose();
        }
    }

    /** Stat card whose accent bar grows on hover. */
    static class Card extends JPanel {
        private float progress;
        private boolean hover;
        private final Timer timer = new Timer(15, null);

        Card(String name, JLabel value) {
            super(new GridLayout(2, 1));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 18, 12, 18));
            add(new JLabel(name));
            add(value);
            timer.addActionListener(e -> {
                progress = Math.max(0, Math.min(1, progress + (hover ? 0.08f : -0.08f)));
                if (progress == (hover ? 1 : 0)) timer.stop();
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; timer.start(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; timer.start(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UIManager.getColor("TextField.background"));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.setColor(BLUE);
            int w = (int) ((getWidth() - 36) * (0.15f + 0.85f * progress));
            g2.fillRoundRect(18, getHeight() - 6, w, 4, 4, 4);
            g2.dispose();
        }
    }

    /** Table that highlights the row under the mouse. */
    static class HoverTable extends JTable {
        private int hoverRow = -1;

        HoverTable(TableModel m) {
            super(m);
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { hoverRow = rowAtPoint(e.getPoint()); repaint(); }
                @Override public void mouseExited(MouseEvent e) { hoverRow = -1; repaint(); }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
            Component c = super.prepareRenderer(r, row, col);
            if (!isRowSelected(row)) {
                Color base = getBackground();
                c.setBackground(row != hoverRow ? base : new Color(
                        (base.getRed() * 3 + BLUE.getRed()) / 4,
                        (base.getGreen() * 3 + BLUE.getGreen()) / 4,
                        (base.getBlue() * 3 + BLUE.getBlue()) / 4));
            }
            return c;
        }
    }
}
