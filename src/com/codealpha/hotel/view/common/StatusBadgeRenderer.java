package com.codealpha.hotel.view.common;

import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.PaymentStatus;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class StatusBadgeRenderer extends JLabel implements TableCellRenderer {

    private Color pillBg = ThemeManager.NEUTRAL_BG;
    private Color pillFg = ThemeManager.NEUTRAL_FG;

    public StatusBadgeRenderer() {
        setOpaque(false);
        setHorizontalAlignment(SwingConstants.CENTER);
        setFont(ThemeManager.sansFont(Font.BOLD, 11));
    }

    @Override
    public Component getTableCellRendererComponent(
        JTable table,
        Object value,
        boolean isSelected,
        boolean hasFocus,
        int row,
        int column
    ) {
        String text = value == null ? "-" : value.toString();
        setText(text);
        resolveColors(value, text);
        setForeground(pillFg);
        return this;
    }

    private void resolveColors(Object value, String text) {
        if (value instanceof BookingStatus status) {
            switch (status) {
                case CONFIRMED -> {
                    pillBg = ThemeManager.INFO_BG;
                    pillFg = ThemeManager.INFO_FG;
                }
                case CHECKED_IN -> {
                    pillBg = ThemeManager.SUCCESS_BG;
                    pillFg = ThemeManager.SUCCESS_FG;
                }
                case CHECKED_OUT -> {
                    pillBg = ThemeManager.NEUTRAL_BG;
                    pillFg = ThemeManager.NEUTRAL_FG;
                }
                case CANCELLED -> {
                    pillBg = ThemeManager.DANGER_BG;
                    pillFg = ThemeManager.DANGER_FG;
                }
            }
            return;
        }
        if (value instanceof PaymentStatus ps) {
            switch (ps) {
                case PAID -> {
                    pillBg = ThemeManager.SUCCESS_BG;
                    pillFg = ThemeManager.SUCCESS_FG;
                }
                case PENDING -> {
                    pillBg = ThemeManager.WARN_BG;
                    pillFg = ThemeManager.WARN_FG;
                }
                case REFUNDED -> {
                    pillBg = ThemeManager.INFO_BG;
                    pillFg = ThemeManager.INFO_FG;
                }
            }
            return;
        }

        String upper = text.toUpperCase();
        if ("ACTIVE".equals(upper)) {
            pillBg = ThemeManager.SUCCESS_BG;
            pillFg = ThemeManager.SUCCESS_FG;
        } else if ("INACTIVE".equals(upper) || "DEACTIVATED".equals(upper)) {
            pillBg = ThemeManager.DANGER_BG;
            pillFg = ThemeManager.DANGER_FG;
        } else {
            pillBg = ThemeManager.NEUTRAL_BG;
            pillFg = ThemeManager.NEUTRAL_FG;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = Math.min(getWidth() - 12, Math.max(82, getPreferredSize().width + 18));
        int h = 24;
        int x = (getWidth() - w) / 2;
        int y = (getHeight() - h) / 2;
        g2.setColor(pillBg);
        g2.fillRoundRect(x, y, w, h, 999, 999);
        g2.dispose();
        super.paintComponent(g);
    }
}