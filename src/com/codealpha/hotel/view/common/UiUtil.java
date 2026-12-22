package com.codealpha.hotel.view.common;

import com.codealpha.hotel.config.AppConfig;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.DoubleFunction;
import java.util.function.LongFunction;

public final class UiUtil {

    private UiUtil() {
    }

    public static JButton primaryButton(String text, Color bg, Color hoverBg) {
        JButton btn = new JButton(text);
        btn.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    public static JButton secondaryButton(String text, Color textColor, Color borderColor) {
        JButton btn = new JButton(text);
        btn.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        btn.setForeground(textColor);
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor, 1, true),
            BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    public static JScrollPane cleanScrollPane(Component view, Color bg) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(bg);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static Border paddedLineBorder(Color lineColor, int padV, int padH) {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(lineColor, 1, true),
            BorderFactory.createEmptyBorder(padV, padH, padV, padH)
        );
    }

    public static JPanel verticalSpacer(int height) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setPreferredSize(new java.awt.Dimension(1, height));
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, height));
        return p;
    }

    public static void animateCountUp(JLabel label, long target, LongFunction<String> formatter, int durationMs) {
        long start = System.currentTimeMillis();
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            double t = Math.min(1.0, (System.currentTimeMillis() - start) / (double) Math.max(1, durationMs));
            double eased = 1.0 - Math.pow(1.0 - t, 3);
            long value = Math.round(target * eased);
            label.setText(formatter.apply(value));
            if (t >= 1.0) {
                label.setText(formatter.apply(target));
                timer.stop();
            }
        });
        label.setText(formatter.apply(0L));
        timer.start();
    }

    public static void animateDoubleCountUp(JLabel label, double target, DoubleFunction<String> formatter, int durationMs) {
        long start = System.currentTimeMillis();
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            double t = Math.min(1.0, (System.currentTimeMillis() - start) / (double) Math.max(1, durationMs));
            double eased = 1.0 - Math.pow(1.0 - t, 3);
            label.setText(formatter.apply(target * eased));
            if (t >= 1.0) {
                label.setText(formatter.apply(target));
                timer.stop();
            }
        });
        label.setText(formatter.apply(0.0));
        timer.start();
    }

    public static Optional<Path> chooseSaveExcelFile(Component parent, String defaultFileName) {
        JFileChooser chooser = new JFileChooser(AppConfig.EXPORTS_DIR.toFile());
        chooser.setDialogTitle("Save Excel File");
        chooser.setSelectedFile(new java.io.File(defaultFileName));
        chooser.setFileFilter(new FileNameExtensionFilter("Excel Workbook (*.xlsx)", "xlsx"));
        int choice = chooser.showSaveDialog(parent);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        Path selected = chooser.getSelectedFile().toPath();
        if (!selected.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            selected = selected.resolveSibling(selected.getFileName() + ".xlsx");
        }
        return Optional.of(selected);
    }
}