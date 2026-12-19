package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

// 模块负责人：陈创川（交互界面 / 统一主题风格与通用组件）
// 集中管理配色、字体、按钮、卡片和表格样式，保持全系统视觉统一、文字对比清晰。
public class UiTheme {
    // 背景与边框
    public static final Color BG = new Color(241, 245, 249);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color ROW_ALT = new Color(248, 250, 252);
    public static final Color ROW_SEL = new Color(219, 234, 254);

    // 导航栏与文字
    public static final Color NAV = new Color(15, 23, 42);
    public static final Color NAV_ACTIVE = new Color(37, 99, 235);
    public static final Color NAV_TEXT = new Color(203, 213, 225);
    public static final Color TEXT = new Color(15, 23, 42);
    public static final Color MUTED = new Color(100, 116, 139);

    // 语义色（主操作/成功/提醒/危险）
    public static final Color ACCENT = new Color(37, 99, 235);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color SECONDARY = new Color(241, 245, 249);

    // 字体
    public static final Font SMALL = new Font("Microsoft YaHei", Font.PLAIN, 12);
    public static final Font BASE = new Font("Microsoft YaHei", Font.PLAIN, 13);
    public static final Font BOLD = new Font("Microsoft YaHei", Font.BOLD, 13);
    public static final Font SUBTITLE = new Font("Microsoft YaHei", Font.BOLD, 15);
    public static final Font TITLE = new Font("Microsoft YaHei", Font.BOLD, 20);
    public static final Font KPI = new Font("Microsoft YaHei", Font.BOLD, 22);

    // 左侧导航按钮
    public static JButton navButton(String text) {
        JButton b = new JButton(text);
        b.setFont(BOLD);
        b.setBackground(NAV);
        b.setForeground(NAV_TEXT);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(11, 20, 11, 16));
        return b;
    }

    // 切换导航按钮选中高亮状态
    public static void setNavActive(JButton b, boolean active) {
        b.setBackground(active ? NAV_ACTIVE : NAV);
        b.setForeground(active ? Color.WHITE : NAV_TEXT);
    }

    // 保留旧方法名，默认为主按钮样式
    public static JButton actionButton(String text) {
        return primaryButton(text);
    }

    public static JButton primaryButton(String text) {
        return styledButton(text, ACCENT, Color.WHITE, ACCENT);
    }

    public static JButton successButton(String text) {
        return styledButton(text, SUCCESS, Color.WHITE, SUCCESS);
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, DANGER, Color.WHITE, DANGER);
    }

    public static JButton secondaryButton(String text) {
        return styledButton(text, SECONDARY, TEXT, BORDER);
    }

    private static JButton styledButton(String text, Color bg, Color fg, Color borderColor) {
        JButton b = new JButton(text);
        b.setFont(BASE);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        // 强制自绘背景，避免 Windows 系统外观忽略自定义按钮底色
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Border outer = BorderFactory.createLineBorder(borderColor, 1);
        Border inner = BorderFactory.createEmptyBorder(5, 13, 5, 13);
        b.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        return b;
    }

    // 白色圆润感卡片容器（带细边框和内边距）
    public static JPanel cardPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBackground(CARD);
        Border line = BorderFactory.createLineBorder(BORDER, 1);
        Border pad = BorderFactory.createEmptyBorder(12, 14, 12, 14);
        p.setBorder(BorderFactory.createCompoundBorder(line, pad));
        return p;
    }

    // 指标卡片：顶部小标题 + 中间大数字 + 底部说明
    public static JPanel kpiCard(String title, JLabel valueLabel, Color accent, String subText) {
        JPanel card = cardPanel();
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(3, 1, 1, 1, accent),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        JLabel t = new JLabel(title);
        t.setFont(SMALL);
        t.setForeground(MUTED);
        valueLabel.setFont(KPI);
        valueLabel.setForeground(accent);
        card.add(t, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        if (subText != null && !subText.isEmpty()) {
            JLabel sub = new JLabel(subText);
            sub.setFont(SMALL);
            sub.setForeground(MUTED);
            card.add(sub, BorderLayout.SOUTH);
        }
        return card;
    }

    // 统一表格美化（表头样式、隔行变色、选中高亮、留白）
    public static void styleTable(JTable table) {
        table.setFont(BASE);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setSelectionBackground(ROW_SEL);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(8, 1));

        JTableHeader header = table.getTableHeader();
        header.setFont(BOLD);
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(TEXT);
        header.setPreferredSize(new Dimension(header.getWidth(), 34));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? CARD : ROW_ALT);
                    c.setForeground(TEXT);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SUBTITLE);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel hintLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SMALL);
        l.setForeground(MUTED);
        return l;
    }

    public static void pad(JComponent c) {
        c.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        c.setBackground(BG);
    }
}
