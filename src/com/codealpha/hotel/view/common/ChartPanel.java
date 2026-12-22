package com.codealpha.hotel.view.common;

import com.codealpha.hotel.model.CategoryCount;
import com.codealpha.hotel.model.DailyRevenue;
import com.codealpha.hotel.util.MoneyUtil;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Arc2D;
import java.util.ArrayList;
import java.util.List;

public class ChartPanel extends JPanel {

    public enum Mode {
        BAR_REVENUE,
        DONUT_CATEGORIES
    }

    private static final Color[] PALETTE = {
        new Color(0x0D9488),
        new Color(0x2563EB),
        new Color(0xD97706),
        new Color(0x7C3AED),
        new Color(0xDB2777),
        new Color(0x059669)
    };

    private final Mode mode;
    private final String title;
    private List<DailyRevenue> revenueSeries = List.of();
    private List<CategoryCount> categorySeries = List.of();
    private float animProgress = 1f;
    private int hoveredIndex = -1;
    private Point mousePoint;
    private Timer animTimer;

    private ChartPanel(Mode mode, String title) {
        this.mode = mode;
        this.title = title;
        setOpaque(false);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mousePoint = e.getPoint();
                updateHover(e.getPoint());
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredIndex = -1;
                mousePoint = null;
                repaint();
            }
        });
    }

    public static ChartPanel revenueBarChart(String title) {
        return new ChartPanel(Mode.BAR_REVENUE, title);
    }

    public static ChartPanel categoryDonutChart(String title) {
        return new ChartPanel(Mode.DONUT_CATEGORIES, title);
    }

    public void setRevenueData(List<DailyRevenue> data) {
        this.revenueSeries = data == null ? List.of() : new ArrayList<>(data);
        replayAnimation();
    }

    public void setCategoryData(List<CategoryCount> data) {
        this.categorySeries = data == null ? List.of() : new ArrayList<>(data);
        replayAnimation();
    }

    public void replayAnimation() {
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
        animProgress = 0f;
        long start = System.currentTimeMillis();
        animTimer = new Timer(16, e -> {
            float raw = Math.min(1f, (System.currentTimeMillis() - start) / 620f);
            animProgress = 1f - (float) Math.pow(1f - raw, 3);
            repaint();
            if (raw >= 1f) {
                animTimer.stop();
            }
        });
        animTimer.start();
    }

    private void updateHover(Point p) {
        int next = -1;
        if (mode == Mode.BAR_REVENUE && !revenueSeries.isEmpty()) {
            int padLeft = 64;
            int padRight = 20;
            int chartW = Math.max(1, getWidth() - padLeft - padRight);
            if (p.x >= padLeft && p.x <= padLeft + chartW) {
                int idx = (int) (((p.x - padLeft) / (double) chartW) * revenueSeries.size());
                if (idx >= 0 && idx < revenueSeries.size()) {
                    next = idx;
                }
            }
        }
        if (next != hoveredIndex) {
            hoveredIndex = next;
            repaint();
        } else if (mousePoint != null && hoveredIndex != -1) {
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setColor(ThemeManager.ADMIN_TEXT);
        g2.setFont(ThemeManager.sansFont(Font.BOLD, 14));
        g2.drawString(title, 10, 22);

        if (mode == Mode.BAR_REVENUE) {
            paintBarChart(g2);
        } else {
            paintDonutChart(g2);
        }
        g2.dispose();
    }

    private void paintBarChart(Graphics2D g2) {
        int padLeft = 68;
        int padRight = 18;
        int padTop = 44;
        int padBottom = 38;
        int chartW = Math.max(20, getWidth() - padLeft - padRight);
        int chartH = Math.max(20, getHeight() - padTop - padBottom);

        if (revenueSeries.isEmpty()) {
            drawEmptyMessage(g2, "No revenue data available");
            return;
        }

        long maxVal = 100_00L;
        for (DailyRevenue dr : revenueSeries) {
            if (dr.revenuePaise() > maxVal) {
                maxVal = dr.revenuePaise();
            }
        }

        g2.setFont(ThemeManager.sansFont(Font.PLAIN, 10));
        for (int i = 0; i <= 4; i++) {
            int y = padTop + chartH - (chartH * i) / 4;
            g2.setColor(new Color(0xE2E8F0));
            g2.drawLine(padLeft, y, padLeft + chartW, y);
            long tickPaise = (maxVal * i) / 4;
            String label = MoneyUtil.formatPaiseWholeOrDecimal(tickPaise);
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(ThemeManager.ADMIN_MUTED);
            g2.drawString(label, padLeft - fm.stringWidth(label) - 8, y + 4);
        }

        int count = revenueSeries.size();
        double slotW = chartW / (double) count;
        int barW = Math.max(4, (int) Math.floor(slotW * 0.62));

        for (int i = 0; i < count; i++) {
            DailyRevenue dr = revenueSeries.get(i);
            int barX = padLeft + (int) Math.round(i * slotW + (slotW - barW) / 2.0);
            int fullH = (int) Math.round((dr.revenuePaise() / (double) maxVal) * chartH);
            int barH = Math.max(dr.revenuePaise() > 0 ? 2 : 0, Math.round(fullH * animProgress));
            int barY = padTop + chartH - barH;

            g2.setColor(i == hoveredIndex ? ThemeManager.ADMIN_ACCENT_HOVER : ThemeManager.ADMIN_ACCENT);
            g2.fillRoundRect(barX, barY, barW, barH, 4, 4);

            if (i == 0 || i == count / 2 || i == count - 1) {
                String dLabel = dr.date().substring(5);
                g2.setColor(ThemeManager.ADMIN_MUTED);
                g2.setFont(ThemeManager.sansFont(Font.PLAIN, 10));
                g2.drawString(dLabel, barX - 4, padTop + chartH + 18);
            }
        }

        if (hoveredIndex >= 0 && hoveredIndex < revenueSeries.size() && mousePoint != null) {
            DailyRevenue dr = revenueSeries.get(hoveredIndex);
            String tip = dr.date() + ": " + MoneyUtil.formatPaise(dr.revenuePaise());
            g2.setFont(ThemeManager.sansFont(Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(tip) + 16;
            int th = 24;
            int tx = Math.min(getWidth() - tw - 8, Math.max(8, mousePoint.x - tw / 2));
            int ty = Math.max(26, mousePoint.y - 32);
            g2.setColor(ThemeManager.ADMIN_SIDEBAR);
            g2.fillRoundRect(tx, ty, tw, th, 8, 8);
            g2.setColor(Color.WHITE);
            g2.drawString(tip, tx + 8, ty + 16);
        }
    }

    private void paintDonutChart(Graphics2D g2) {
        if (categorySeries.isEmpty()) {
            drawEmptyMessage(g2, "No bookings yet");
            return;
        }
        int total = categorySeries.stream().mapToInt(CategoryCount::count).sum();
        if (total == 0) {
            drawEmptyMessage(g2, "No bookings yet");
            return;
        }

        int areaW = getWidth();
        int areaH = getHeight() - 36;
        int diameter = Math.max(90, Math.min(areaW / 2 - 20, areaH - 28));
        int cx = 24;
        int cy = 40 + (areaH - diameter) / 2;

        double startAngle = 90.0;
        double sweepLimit = 360.0 * animProgress;
        double accumulated = 0.0;

        for (int i = 0; i < categorySeries.size(); i++) {
            CategoryCount cc = categorySeries.get(i);
            double fullSlice = (cc.count() / (double) total) * 360.0;
            double visibleSlice = Math.max(0.0, Math.min(fullSlice, sweepLimit - accumulated));
            if (visibleSlice > 0.1) {
                g2.setColor(PALETTE[i % PALETTE.length]);
                g2.fill(new Arc2D.Double(cx, cy, diameter, diameter, startAngle, -visibleSlice, Arc2D.PIE));
            }
            startAngle -= fullSlice;
            accumulated += fullSlice;
        }

        int inner = (int) (diameter * 0.56);
        int ix = cx + (diameter - inner) / 2;
        int iy = cy + (diameter - inner) / 2;
        g2.setColor(Color.WHITE);
        g2.fillOval(ix, iy, inner, inner);

        g2.setColor(ThemeManager.ADMIN_TEXT);
        g2.setFont(ThemeManager.sansFont(Font.BOLD, 18));
        String totalStr = String.valueOf(total);
        FontMetrics fmTotal = g2.getFontMetrics();
        g2.drawString(totalStr, ix + (inner - fmTotal.stringWidth(totalStr)) / 2, iy + inner / 2 + 2);
        g2.setFont(ThemeManager.sansFont(Font.PLAIN, 10));
        g2.setColor(ThemeManager.ADMIN_MUTED);
        String sub = "Bookings";
        FontMetrics fmSub = g2.getFontMetrics();
        g2.drawString(sub, ix + (inner - fmSub.stringWidth(sub)) / 2, iy + inner / 2 + 16);

        int lx = cx + diameter + 24;
        int ly = cy + 12;
        g2.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        for (int i = 0; i < categorySeries.size(); i++) {
            CategoryCount cc = categorySeries.get(i);
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillRoundRect(lx, ly - 10, 12, 12, 4, 4);
            g2.setColor(ThemeManager.ADMIN_TEXT);
            int pct = (int) Math.round((cc.count() * 100.0) / total);
            g2.drawString(cc.category() + " (" + cc.count() + " · " + pct + "%)", lx + 18, ly);
            ly += 24;
        }
    }

    private void drawEmptyMessage(Graphics2D g2, String message) {
        g2.setColor(ThemeManager.ADMIN_MUTED);
        g2.setFont(ThemeManager.sansFont(Font.ITALIC, 13));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(message, (getWidth() - fm.stringWidth(message)) / 2, getHeight() / 2);
    }
}