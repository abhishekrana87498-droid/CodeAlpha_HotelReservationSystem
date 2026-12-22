package com.codealpha.hotel.view.common;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

public final class ThemeManager {

    public static final Color CUST_BG = new Color(0xFAF5EE);
    public static final Color CUST_SURFACE = Color.WHITE;
    public static final Color CUST_SIDEBAR = new Color(0x2F221C);
    public static final Color CUST_SIDEBAR_ACTIVE = new Color(0x4A352C);
    public static final Color CUST_ACCENT = new Color(0xC2593F);
    public static final Color CUST_ACCENT_HOVER = new Color(0xA6442D);
    public static final Color CUST_ACCENT_SOFT = new Color(0xFBECE7);
    public static final Color CUST_GOLD = new Color(0xC98A3A);
    public static final Color CUST_TEXT = new Color(0x2B211B);
    public static final Color CUST_MUTED = new Color(0x7A6A60);
    public static final Color CUST_BORDER = new Color(0xE8DDD0);

    public static final Color ADMIN_BG = new Color(0xF1F5F9);
    public static final Color ADMIN_SURFACE = Color.WHITE;
    public static final Color ADMIN_SIDEBAR = new Color(0x0F172A);
    public static final Color ADMIN_SIDEBAR_HOVER = new Color(0x1E293B);
    public static final Color ADMIN_ACCENT = new Color(0x0D9488);
    public static final Color ADMIN_ACCENT_HOVER = new Color(0x0F766E);
    public static final Color ADMIN_ACCENT_SOFT = new Color(0xCCFBF1);
    public static final Color ADMIN_TEXT = new Color(0x0F172A);
    public static final Color ADMIN_MUTED = new Color(0x64748B);
    public static final Color ADMIN_BORDER = new Color(0xCBD5E1);

    public static final Color SUCCESS_BG = new Color(0xDCFCE7);
    public static final Color SUCCESS_FG = new Color(0x166534);
    public static final Color INFO_BG = new Color(0xDBEAFE);
    public static final Color INFO_FG = new Color(0x1E40AF);
    public static final Color WARN_BG = new Color(0xFEF3C7);
    public static final Color WARN_FG = new Color(0x92400E);
    public static final Color DANGER_BG = new Color(0xFEE2E2);
    public static final Color DANGER_FG = new Color(0x991B1B);
    public static final Color NEUTRAL_BG = new Color(0xE2E8F0);
    public static final Color NEUTRAL_FG = new Color(0x334155);

    private ThemeManager() {
    }

    public static void initLookAndFeel() {
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("defaultFont", sansFont(Font.PLAIN, 13));
    }

    public static Font serifFont(int style, int size) {
        return new Font("Georgia", style, size);
    }

    public static Font sansFont(int style, int size) {
        return new Font("Segoe UI", style, size);
    }
}