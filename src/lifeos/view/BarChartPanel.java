package lifeos.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

// 模块负责人：成员B（自绘柱状图 / 双缓冲 / 实际与预测分色）
public class BarChartPanel extends JPanel {
    private List<String> labels = new ArrayList<>();
    private List<Double> values = new ArrayList<>();
    private int forecastFrom = Integer.MAX_VALUE; // 该下标起为预测（浅色）

    public BarChartPanel() {
        setBackground(Color.WHITE);
        setDoubleBuffered(true);
        setPreferredSize(new Dimension(400, 260));
    }

    public void setData(List<String> l, List<Double> v, int forecastFrom) {
        labels = l; values = v; this.forecastFrom = forecastFrom;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int n = values.size();
        if (n == 0) {
            g2.setColor(Color.GRAY);
            g2.drawString("暂无数据", getWidth() / 2 - 30, getHeight() / 2);
            return;
        }
        int left = 45, bottom = getHeight() - 30, top = 20, right = getWidth() - 15;
        double max = 1;
        for (double v : values) max = Math.max(max, v);

        // 坐标轴
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawLine(left, top, left, bottom);
        g2.drawLine(left, bottom, right, bottom);
        g2.setFont(new java.awt.Font("Microsoft YaHei", java.awt.Font.PLAIN, 10));
        g2.setColor(Color.GRAY);
        g2.drawString(String.format("%.0f", max), 5, top + 8);
        g2.drawString("0", 5, bottom);

        int slot = (right - left) / n;
        int bw = Math.max(6, (int) (slot * 0.6));
        for (int i = 0; i < n; i++) {
            double v = values.get(i);
            int h = (int) (v / max * (bottom - top));
            int x = left + i * slot + (slot - bw) / 2;
            g2.setColor(i >= forecastFrom ? new Color(147, 197, 253) : UiTheme.ACCENT);
            g2.fillRect(x, bottom - h, bw, h);
            g2.setColor(Color.DARK_GRAY);
            String val = String.format("%.0f", v);
            g2.drawString(val, x + bw / 2 - 8, bottom - h - 4);
            if (n <= 10 || i % 2 == 0) {
                String lb = labels.get(i);
                g2.drawString(lb, x + bw / 2 - 16, bottom + 14);
            }
        }
    }
}