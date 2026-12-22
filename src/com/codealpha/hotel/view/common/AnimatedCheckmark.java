package com.codealpha.hotel.view.common;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

public class AnimatedCheckmark extends JComponent {

    private float progress = 0f;
    private final Color ringColor = new Color(0x16A34A);
    private final Color fillColor = new Color(0xDCFCE7);

    public AnimatedCheckmark() {
        setPreferredSize(new Dimension(84, 84));
        setMinimumSize(new Dimension(84, 84));
    }

    public void play() {
        progress = 0f;
        long start = System.currentTimeMillis();
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            progress = Math.min(1f, (System.currentTimeMillis() - start) / 520f);
            repaint();
            if (progress >= 1f) {
                timer.stop();
            }
        });
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int size = Math.min(getWidth(), getHeight()) - 10;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;

        float circleProgress = Math.min(1f, progress / 0.55f);
        if (circleProgress > 0f) {
            g2.setColor(fillColor);
            g2.fillOval(x, y, size, size);
            g2.setColor(ringColor);
            g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawArc(x, y, size, size, 90, -Math.round(360 * circleProgress));
        }

        if (progress > 0.45f) {
            float checkT = Math.min(1f, (progress - 0.45f) / 0.55f);
            double x1 = x + size * 0.28;
            double y1 = y + size * 0.52;
            double x2 = x + size * 0.45;
            double y2 = y + size * 0.68;
            double x3 = x + size * 0.74;
            double y3 = y + size * 0.34;

            Path2D path = new Path2D.Double();
            path.moveTo(x1, y1);
            if (checkT <= 0.45f) {
                double seg = checkT / 0.45f;
                path.lineTo(x1 + (x2 - x1) * seg, y1 + (y2 - y1) * seg);
            } else {
                double seg = (checkT - 0.45f) / 0.55f;
                path.lineTo(x2, y2);
                path.lineTo(x2 + (x3 - x2) * seg, y2 + (y3 - y2) * seg);
            }

            g2.setColor(ringColor);
            g2.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
        }

        g2.dispose();
    }
}