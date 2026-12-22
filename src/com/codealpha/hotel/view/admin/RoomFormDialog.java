package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

public class RoomFormDialog extends JDialog {

    private final AdminController controller;
    private final Room existingRoom;

    private final JTextField numberField = new JTextField();
    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{"STANDARD", "DELUXE", "EXECUTIVE", "SUITE"});
    private final JTextField priceRupeesField = new JTextField();
    private final JSpinner capacitySpinner = new JSpinner(new SpinnerNumberModel(2, 1, 12, 1));
    private final JSpinner floorSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 100, 1));
    private final JTextArea descriptionArea = new JTextArea(3, 24);
    private final JCheckBox activeCheck = new JCheckBox("Room is active and bookable", true);
    private final JButton saveBtn = UiUtil.primaryButton(
        "Save Room",
        ThemeManager.ADMIN_ACCENT,
        ThemeManager.ADMIN_ACCENT_HOVER
    );

    private boolean saved = false;

    public RoomFormDialog(JFrame owner, AdminController controller, Room existingRoom) {
        super(owner, existingRoom == null ? "Add New Room" : "Edit Room " + existingRoom.number(), true);
        this.controller = controller;
        this.existingRoom = existingRoom;

        setSize(470, 500);
        setLocationRelativeTo(owner);
        setResizable(false);
        buildUi();
        populateIfEdit();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(existingRoom == null ? "Create Room" : "Edit Room #" + existingRoom.number());
        title.setFont(ThemeManager.sansFont(Font.BOLD, 18));
        title.setForeground(ThemeManager.ADMIN_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(14));

        addRow(form, "Room Number", numberField);

        categoryBox.setEditable(true);
        addRow(form, "Category", categoryBox);

        addRow(form, "Price per Night (INR, e.g. 4999 or 4999.50)", priceRupeesField);

        JPanel spinRow = new JPanel(new GridLayout(1, 2, 12, 0));
        spinRow.setOpaque(false);
        spinRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        spinRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        spinRow.add(labeledPanel("Guest Capacity", capacitySpinner));
        spinRow.add(labeledPanel("Floor", floorSpinner));
        form.add(spinRow);
        form.add(Box.createVerticalStrut(10));

        JLabel descLbl = new JLabel("Description & Amenities");
        descLbl.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        descLbl.setForeground(ThemeManager.ADMIN_TEXT);
        descLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        form.add(descLbl);
        form.add(Box.createVerticalStrut(4));
        form.add(descScroll);
        form.add(Box.createVerticalStrut(10));

        activeCheck.setOpaque(false);
        activeCheck.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        activeCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (existingRoom != null) {
            form.add(activeCheck);
        }

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = UiUtil.secondaryButton("Cancel", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
        cancelBtn.addActionListener(e -> dispose());
        saveBtn.addActionListener(e -> submit());
        actions.add(cancelBtn);
        actions.add(saveBtn);

        root.add(form, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void populateIfEdit() {
        if (existingRoom == null) {
            return;
        }
        numberField.setText(existingRoom.number());
        categoryBox.setSelectedItem(existingRoom.category());
        priceRupeesField.setText(MoneyUtil.paiseToEditableRupees(existingRoom.pricePerNight()));
        capacitySpinner.setValue(existingRoom.capacity());
        floorSpinner.setValue(existingRoom.floor());
        descriptionArea.setText(existingRoom.description());
        activeCheck.setSelected(existingRoom.active());
    }

    private void submit() {
        String number = numberField.getText();
        Object catObj = categoryBox.getEditor().getItem();
        String category = catObj != null ? catObj.toString() : "";
        long pricePaise;
        try {
            pricePaise = MoneyUtil.parseRupeesToPaise(priceRupeesField.getText());
        } catch (IllegalArgumentException ex) {
            Toast.show(this, ex.getMessage(), Toast.Type.WARNING);
            return;
        }
        int capacity = (Integer) capacitySpinner.getValue();
        int floor = (Integer) floorSpinner.getValue();
        String desc = descriptionArea.getText();
        boolean active = activeCheck.isSelected();

        SwingWorkerRunner.run(
            this,
            () -> saveBtn.setEnabled(false),
            () -> {
                if (existingRoom == null) {
                    return controller.createRoom(number, category, pricePaise, capacity, floor, desc);
                }
                return controller.updateRoom(
                    existingRoom.id(),
                    number,
                    category,
                    pricePaise,
                    capacity,
                    floor,
                    desc,
                    active
                );
            },
            room -> {
                saved = true;
                dispose();
            },
            () -> saveBtn.setEnabled(true)
        );
    }

    public boolean isSaved() {
        return saved;
    }

    private static void addRow(JPanel form, String label, Component comp) {
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        l.setForeground(ThemeManager.ADMIN_TEXT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (comp instanceof javax.swing.JComponent jc) {
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        }
        form.add(l);
        form.add(Box.createVerticalStrut(4));
        form.add(comp);
        form.add(Box.createVerticalStrut(10));
    }

    private static JPanel labeledPanel(String label, Component comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        l.setForeground(ThemeManager.ADMIN_TEXT);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }
}