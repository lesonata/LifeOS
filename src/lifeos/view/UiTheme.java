package lifeos.view;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;

// 模块负责人：成员B（界面美化 / 统一风格）
// 自定义配色与字体，避免 Swing 默认灰丑外观。
public class UiTheme {
    public static final Color BG = new Color(245, 247, 250);
    public static final Color NAV = new Color(30, 41, 59);
    public static final Color NAV_TEXT = new Color(226, 232, 240);
    public static final Color ACCENT = new Color(37, 99, 235);
    public static final Font BASE = new Font("Microsoft YaHei", Font.PLAIN, 14);
    public static final Font BOLD = new Font("Microsoft YaHei", Font.BOLD, 14);
    public static final Font TITLE = new Font("Microsoft YaHei", Font.BOLD, 20);

    public static JButton navButton(String text) {
        JButton b = new JButton(text);
        b.setFont(BOLD);
        b.setBackground(NAV);
        b.setForeground(NAV_TEXT);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        // 强制自绘背景，避免 Windows 外观忽略 setBackground 导致字色与背景同色
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setHorizontalAlignment(JButton.LEFT);
        b.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        return b;
    }

    public static JButton actionButton(String text) {
        JButton b = new JButton(text);
        b.setFont(BASE);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        // 强制自绘背景，保证白字落在蓝底上（Windows 外观默认不画自定义背景）
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        return b;
    }

    public static void pad(JComponent c) {
        c.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        c.setBackground(BG);
    }
}