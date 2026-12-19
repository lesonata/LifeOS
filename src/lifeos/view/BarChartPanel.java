package lifeos.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

// 模块负责人：陈创川（图表显示 / 自绘柱状图）
// 使用 Graphics2D 双缓冲绘制，支持实际（深色）与预测（浅色）分色显示。
public class BarChartPanel extends JPanel {
    private List<String> labels = new ArrayList<>();
    private List<Double> values = new ArrayList<>();
    private int forecastFrom = Integer.MAX_VALUE; // 该下标起为预测柱（浅蓝）

    public BarChartPanel() {
        setBackground(Color.WHITE);
        setDoubleBuffered(true);
        setPreferredSize(new Dimension(420, 280));
    }

    public void setData(List<String> l, List<Double> v, int forecastFrom) {
        this.labels = l;
        this.values = v;
        this.forecastFrom = forecastFrom;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(UiTheme.SMALL);
        FontMetrics fm = g2.getFontMetrics();

        int n = values.size();
        if (n == 0) {
            g2.setColor(UiTheme.MUTED);
            String empty = "暂无数据";
            g2.drawString(empty, (getWidth() - fm.stringWidth(empty)) / 2, getHeight() / 2);
            return;
        }

        int left = 54, bottom = getHeight() - 36, top = 26, right = getWidth() - 18;
        int chartH = bottom - top;
        double max = 1;
        for (double v : values) max = Math.max(max, v);

        // 绘制横向辅助网格线与 Y 轴刻度
        int steps = 4;
        for (int i = 0; i <= steps; i++) {
            int y = bottom - (chartH * i / steps);
            g2.setColor(i == 0 ? new Color(148, 163, 184) : UiTheme.BORDER);
            g2.drawLine(left, y, right, y);
            String tick = String.format("%.0f", max * i / steps);
            g2.setColor(UiTheme.MUTED);
            g2.drawString(tick, left - fm.stringWidth(tick) - 8, y + fm.getAscent() / 2 - 1);
        }

        // 绘制柱体、顶部数值和 X 轴标签
        int slot = Math.max(1, (right - left) / n);
        int bw = Math.max(8, Math.min(48, (int) (slot * 0.58)));
        for (int i = 0; i < n; i++) {
            double v = Math.max(0, values.get(i));
            int h = (int) Math.round(v / max * chartH);
            int x = left + i * slot + (slot - bw) / 2;
            g2.setColor(i >= forecastFrom ? new Color(147, 197, 253) : UiTheme.ACCENT);
            g2.fillRect(x, bottom - h, bw, h);

            String val = String.format("%.0f", v);
            g2.setColor(UiTheme.TEXT);
            int vx = x + (bw - fm.stringWidth(val)) / 2;
            g2.drawString(val, vx, bottom - h - 6);

            if (n <= 10 || i % 2 == 0) {
                String lb = labels.get(i);
                int lx = x + (bw - fm.stringWidth(lb)) / 2;
                g2.setColor(UiTheme.MUTED);
                g2.drawString(lb, lx, bottom + 18);
            }
        }
    }
}
