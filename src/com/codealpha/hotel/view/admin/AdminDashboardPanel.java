package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.CategoryCount;
import com.codealpha.hotel.model.DailyRevenue;
import com.codealpha.hotel.model.DashboardStats;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.ChartPanel;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

public class AdminDashboardPanel extends JPanel {

    private final AdminController controller;

    private final JLabel occupancyVal = new JLabel("0.0%");
    private final JLabel occupancySub = new JLabel("0 / 0 active rooms");
    private final JLabel checkInsVal = new JLabel("0");
    private final JLabel checkOutsSub = new JLabel("0 check-outs today");
    private final JLabel revenueVal = new JLabel("₹0");
    private final JLabel activeBookingsVal = new JLabel("0");

    private final ChartPanel revenueChart = ChartPanel.revenueBarChart("Revenue by Day (Last 30 Days)");
    private final ChartPanel categoryChart = ChartPanel.categoryDonutChart("Bookings by Room Category");
    private final JButton refreshBtn = UiUtil.secondaryButton("Refresh", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);

    public AdminDashboardPanel(AdminController controller) {
        this.controller = controller;
        buildUi();
        refresh();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeManager.ADMIN_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Operations Dashboard");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.ADMIN_TEXT);

        JLabel subtitle = new JLabel("Live occupancy, daily revenue velocity, and category demand");
        subtitle.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        subtitle.setForeground(ThemeManager.ADMIN_MUTED);

        titles.add(title);
        titles.add(Box.createVerticalStrut(2));
        titles.add(subtitle);

        refreshBtn.addActionListener(e -> refresh());
        header.add(titles, BorderLayout.WEST);
        header.add(refreshBtn, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiRow.setOpaque(false);
        kpiRow.setPreferredSize(new Dimension(0, 112));

        kpiRow.add(kpiCard("OCCUPANCY TODAY", occupancyVal, occupancySub, ThemeManager.ADMIN_ACCENT));
        kpiRow.add(kpiCard("TODAY'S CHECK-INS", checkInsVal, checkOutsSub, new Color(0x2563EB)));
        kpiRow.add(kpiCard("REVENUE THIS MONTH", revenueVal, new JLabel("Non-cancelled bookings"), new Color(0x059669)));
        kpiRow.add(kpiCard("ACTIVE BOOKINGS", activeBookingsVal, new JLabel("Confirmed & checked-in"), new Color(0x7C3AED)));

        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        chartsRow.setOpaque(false);

        AnimatedCard barCard = new AnimatedCard(new BorderLayout());
        barCard.setArc(10);
        barCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_ACCENT);
        barCard.add(revenueChart, BorderLayout.CENTER);

        AnimatedCard donutCard = new AnimatedCard(new BorderLayout());
        donutCard.setArc(10);
        donutCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_ACCENT);
        donutCard.add(categoryChart, BorderLayout.CENTER);

        chartsRow.add(barCard);
        chartsRow.add(donutCard);

        center.add(kpiRow, BorderLayout.NORTH);
        center.add(chartsRow, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    public void refresh() {
        SwingWorkerRunner.run(
            this,
            () -> refreshBtn.setEnabled(false),
            () -> {
                DashboardStats stats = controller.getDashboardStats();
                List<DailyRevenue> rev = controller.getDailyRevenueLast30Days();
                List<CategoryCount> cats = controller.getCategoryDistribution();
                return new Object[]{stats, rev, cats};
            },
            data -> {
                DashboardStats stats = (DashboardStats) data[0];
                @SuppressWarnings("unchecked")
                List<DailyRevenue> rev = (List<DailyRevenue>) data[1];
                @SuppressWarnings("unchecked")
                List<CategoryCount> cats = (List<CategoryCount>) data[2];

                UiUtil.animateDoubleCountUp(occupancyVal, stats.occupancyPercent(), v -> String.format("%.1f%%", v), 550);
                occupancySub.setText(stats.occupiedRoomsToday() + " / " + stats.totalActiveRooms() + " active rooms");

                UiUtil.animateCountUp(checkInsVal, stats.todaysCheckIns(), String::valueOf, 450);
                checkOutsSub.setText(stats.todaysCheckOuts() + " check-out(s) scheduled today");

                UiUtil.animateCountUp(revenueVal, stats.revenueThisMonthPaise(), MoneyUtil::formatPaiseWholeOrDecimal, 620);
                UiUtil.animateCountUp(activeBookingsVal, stats.activeBookings(), String::valueOf, 450);

                revenueChart.setRevenueData(rev);
                categoryChart.setCategoryData(cats);
            },
            () -> refreshBtn.setEnabled(true)
        );
    }

    private static AnimatedCard kpiCard(String title, JLabel valueLabel, JLabel subLabel, Color accentColor) {
        AnimatedCard card = new AnimatedCard(new BorderLayout(0, 6));
        card.setArc(10);
        card.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, accentColor);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ThemeManager.sansFont(Font.BOLD, 11));
        titleLbl.setForeground(ThemeManager.ADMIN_MUTED);

        valueLabel.setFont(ThemeManager.sansFont(Font.BOLD, 26));
        valueLabel.setForeground(ThemeManager.ADMIN_TEXT);

        subLabel.setFont(ThemeManager.sansFont(Font.PLAIN, 11));
        subLabel.setForeground(accentColor);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLabel, BorderLayout.SOUTH);
        return card;
    }
}