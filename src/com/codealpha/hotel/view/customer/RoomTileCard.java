package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

public class RoomTileCard extends AnimatedCard {

    private final Room room;
    private final JButton selectBtn;
    private boolean selected;

    public RoomTileCard(Room room, boolean selected, Consumer<Room> onSelect) {
        super(new BorderLayout(0, 10));
        this.room = room;
        this.selected = selected;

        enableHoverLift(true);
        setArc(18);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(290, 235));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel catPill = new JLabel(room.category());
        catPill.setFont(ThemeManager.sansFont(Font.BOLD, 10));
        catPill.setForeground(ThemeManager.CUST_ACCENT_HOVER);
        catPill.setOpaque(true);
        catPill.setBackground(ThemeManager.CUST_ACCENT_SOFT);
        catPill.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));

        JLabel floorLabel = new JLabel("Floor " + room.floor() + " · Max " + room.capacity() + " guests");
        floorLabel.setFont(ThemeManager.sansFont(Font.PLAIN, 11));
        floorLabel.setForeground(ThemeManager.CUST_MUTED);

        top.add(catPill, BorderLayout.WEST);
        top.add(floorLabel, BorderLayout.EAST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Room " + room.number());
        title.setFont(ThemeManager.serifFont(Font.BOLD, 19));
        title.setForeground(ThemeManager.CUST_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><body style='width:230px'>" + escapeHtml(room.description()) + "</body></html>");
        desc.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        desc.setForeground(ThemeManager.CUST_MUTED);
        desc.setAlignmentX(LEFT_ALIGNMENT);

        JPanel amenities = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        amenities.setOpaque(false);
        amenities.setAlignmentX(LEFT_ALIGNMENT);
        amenities.add(amenityChip("Wi-Fi"));
        amenities.add(amenityChip("A/C"));
        if ("SUITE".equalsIgnoreCase(room.category()) || "EXECUTIVE".equalsIgnoreCase(room.category())) {
            amenities.add(amenityChip("Lounge"));
        } else {
            amenities.add(amenityChip("Breakfast"));
        }

        center.add(title);
        center.add(Box.createVerticalStrut(6));
        center.add(desc);
        center.add(Box.createVerticalStrut(8));
        center.add(amenities);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JLabel priceLabel = new JLabel(MoneyUtil.formatPaiseWholeOrDecimal(room.pricePerNight()) + " / night");
        priceLabel.setFont(ThemeManager.serifFont(Font.BOLD, 15));
        priceLabel.setForeground(ThemeManager.CUST_ACCENT);

        selectBtn = UiUtil.secondaryButton(
            selected ? "Selected" : "Select",
            selected ? Color.WHITE : ThemeManager.CUST_ACCENT,
            ThemeManager.CUST_ACCENT
        );
        if (selected) {
            selectBtn.setBackground(ThemeManager.CUST_ACCENT);
            selectBtn.setOpaque(true);
        }
        selectBtn.addActionListener(e -> onSelect.accept(room));

        footer.add(priceLabel, BorderLayout.WEST);
        footer.add(selectBtn, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onSelect.accept(room);
            }
        });

        applySelectionColors();
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        selectBtn.setText(selected ? "Selected" : "Select");
        if (selected) {
            selectBtn.setBackground(ThemeManager.CUST_ACCENT);
            selectBtn.setForeground(Color.WHITE);
            selectBtn.setOpaque(true);
        } else {
            selectBtn.setBackground(Color.WHITE);
            selectBtn.setForeground(ThemeManager.CUST_ACCENT);
        }
        applySelectionColors();
    }

    public Room getRoom() {
        return room;
    }

    private void applySelectionColors() {
        if (selected) {
            setCardColors(new Color(0xFFFDFB), ThemeManager.CUST_ACCENT, ThemeManager.CUST_ACCENT);
        } else {
            setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        }
    }

    private static JLabel amenityChip(String text) {
        JLabel chip = new JLabel(text);
        chip.setFont(ThemeManager.sansFont(Font.PLAIN, 10));
        chip.setForeground(ThemeManager.CUST_TEXT);
        chip.setOpaque(true);
        chip.setBackground(ThemeManager.CUST_BG);
        chip.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemeManager.CUST_BORDER, 1, true),
            BorderFactory.createEmptyBorder(2, 7, 2, 7)
        ));
        return chip;
    }

    private static String escapeHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}