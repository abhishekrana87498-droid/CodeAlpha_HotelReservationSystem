package com.codealpha.hotel.view.common;

import com.codealpha.hotel.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DatePickerField extends JPanel {

    private final JTextField textField = new JTextField(10);
    private final JButton pickerButton = new JButton("Cal");
    private final List<Runnable> changeListeners = new ArrayList<>();
    private LocalDate selectedDate;

    public DatePickerField(LocalDate initialDate) {
        setLayout(new BorderLayout(4, 0));
        setOpaque(false);

        textField.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        setDate(initialDate);

        pickerButton.setFont(ThemeManager.sansFont(Font.BOLD, 11));
        pickerButton.setFocusPainted(false);
        pickerButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pickerButton.setPreferredSize(new Dimension(46, 28));
        pickerButton.addActionListener(e -> showCalendarPopup());

        add(textField, BorderLayout.CENTER);
        add(pickerButton, BorderLayout.EAST);
    }

    public LocalDate getDate() {
        LocalDate parsed = DateUtil.parseIsoDate(textField.getText());
        this.selectedDate = parsed;
        return parsed;
    }

    public void setDate(LocalDate date) {
        this.selectedDate = date;
        textField.setText(date != null ? DateUtil.formatIso(date) : "");
    }

    public void addDateChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    private void showCalendarPopup() {
        LocalDate base;
        try {
            base = getDate();
        } catch (IllegalArgumentException ex) {
            base = LocalDate.now();
        }

        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(ThemeManager.ADMIN_BORDER));

        final YearMonth[] viewingMonth = {YearMonth.from(base)};
        JPanel root = new JPanel(new BorderLayout(6, 6));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(ThemeManager.sansFont(Font.BOLD, 13));

        JButton prevBtn = new JButton("<");
        JButton nextBtn = new JButton(">");
        prevBtn.setFocusPainted(false);
        nextBtn.setFocusPainted(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(prevBtn, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(nextBtn, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(0, 7, 3, 3));
        grid.setOpaque(false);

        Runnable rebuildGrid = () -> {
            grid.removeAll();
            YearMonth ym = viewingMonth[0];
            monthLabel.setText(
                ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + ym.getYear()
            );

            for (DayOfWeek dow : DayOfWeek.values()) {
                JLabel d = new JLabel(dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).substring(0, 2), SwingConstants.CENTER);
                d.setFont(ThemeManager.sansFont(Font.BOLD, 11));
                d.setForeground(ThemeManager.ADMIN_MUTED);
                grid.add(d);
            }

            int leadingBlanks = ym.atDay(1).getDayOfWeek().getValue() - 1;
            for (int i = 0; i < leadingBlanks; i++) {
                grid.add(new JLabel(""));
            }

            LocalDate today = LocalDate.now();
            for (int day = 1; day <= ym.lengthOfMonth(); day++) {
                LocalDate date = ym.atDay(day);
                JButton dayBtn = new JButton(String.valueOf(day));
                dayBtn.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
                dayBtn.setFocusPainted(false);
                dayBtn.setBorderPainted(false);
                dayBtn.setPreferredSize(new Dimension(34, 28));
                dayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                if (date.equals(selectedDate)) {
                    dayBtn.setBackground(ThemeManager.ADMIN_ACCENT);
                    dayBtn.setForeground(Color.WHITE);
                } else if (date.equals(today)) {
                    dayBtn.setBackground(ThemeManager.ADMIN_ACCENT_SOFT);
                    dayBtn.setForeground(ThemeManager.ADMIN_ACCENT_HOVER);
                } else {
                    dayBtn.setBackground(Color.WHITE);
                    dayBtn.setForeground(ThemeManager.ADMIN_TEXT);
                }
                dayBtn.setOpaque(true);
                dayBtn.addActionListener(ev -> {
                    setDate(date);
                    popup.setVisible(false);
                    for (Runnable r : changeListeners) {
                        r.run();
                    }
                });
                grid.add(dayBtn);
            }

            grid.revalidate();
            grid.repaint();
            popup.pack();
        };

        prevBtn.addActionListener(e -> {
            viewingMonth[0] = viewingMonth[0].minusMonths(1);
            rebuildGrid.run();
        });
        nextBtn.addActionListener(e -> {
            viewingMonth[0] = viewingMonth[0].plusMonths(1);
            rebuildGrid.run();
        });

        root.add(header, BorderLayout.NORTH);
        root.add(grid, BorderLayout.CENTER);
        popup.add(root);

        rebuildGrid.run();
        popup.show(pickerButton, -190, pickerButton.getHeight() + 2);
    }
}