package com.codealpha.hotel.view.common;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class AnimatedCard extends JPanel {

    private Color cardBackground = Color.WHITE;
    private Color borderColor = new Color(0xE2E8F0);
    private Color hoverBorderColor = ThemeManager.CUST_ACCENT;
    private int arc = 16;
    private boolean hoverLiftEnabled = false;
    private float hoverProgress = 0f;
    private boolean hovered = false;
    private Timer animTimer;

    public AnimatedCard(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
    }

    public void setCardColors(Color bg, Color border, Color hoverBorder) {
        this.cardBackground = bg;
        this.borderColor = border;
        this.hoverBorderColor = hoverBorder;
        repaint();
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public void enableHoverLift(boolean enabled) {
        if (this.hoverLiftEnabled == enabled) {
            return;
        }
        this.hoverLiftEnabled = enabled;
        if (enabled) {
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setHovered(true);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (!contains(e.getPoint())) {
                        setHovered(false);
                    }
                }
            });
        }
    }

    private void setHovered(boolean target) {
        if (hovered == target) {
            return;
        }
        hovered = target;
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
        animTimer = new Timer(16, e -> {
            float step = 0.14f;
            if (hovered) {
                hoverProgress = Math.min(1f, hoverProgress + step);
                if (hoverProgress >= 1f) {
                    animTimer.stop();
                }
            } else {
                hoverProgress = Math.max(0f, hoverProgress - step);
                if (hoverProgress <= 0f) {
                    animTimer.stop();
                }
            }
            repaint();
        });
        animTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int liftOffset = hoverLiftEnabled ? Math.round(hoverProgress * 4f) : 0;
        int shadowAlpha = hoverLiftEnabled ? Math.round(18 + hoverProgress * 24) : 14;
        int cardY = 4 - liftOffset;
        int cardW = getWidth() - 6;
        int cardH = getHeight() - 8;

        g2.setColor(new Color(0, 0, 0, shadowAlpha));
        g2.fillRoundRect(3, cardY + 3 + liftOffset / 2, cardW, cardH, arc, arc);

        g2.setColor(cardBackground);
        g2.fillRoundRect(3, cardY, cardW, cardH, arc, arc);

        Color strokeColor = interpolate(borderColor, hoverBorderColor, hoverLiftEnabled ? hoverProgress : 0f);
        g2.setColor(strokeColor);
        g2.setStroke(new BasicStroke(hoverProgress > 0.5f && hoverLiftEnabled ? 1.5f : 1f));
        g2.drawRoundRect(3, cardY, cardW, cardH, arc, arc);

        g2.dispose();
        super.paintComponent(g);
    }

    private static Color interpolate(Color c1, Color c2, float t) {
        int r = Math.round(c1.getRed() + (c2.getRed() - c1.getRed()) * t);
        int g = Math.round(c1.getGreen() + (c2.getGreen() - c1.getGreen()) * t);
        int b = Math.round(c1.getBlue() + (c2.getBlue() - c1.getBlue()) * t);
        return new Color(r, g, b);
    }
}