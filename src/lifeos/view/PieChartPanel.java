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

// 模块负责人：陈创川（图表显示 / 自绘饼图）
// 使用 Graphics2D 双缓冲绘制分类占比饼图与右侧图例（名称、百分比、金额）。
public class PieChartPanel extends JPanel {
    private static final Color[] PALETTE = {
        new Color(37, 99, 235), new Color(22, 163, 74), new Color(217, 119, 6),
        new Color(147, 51, 234), new Color(220, 38, 38), new Color(13, 148, 136)
    };
    private List<Object[]> data = new ArrayList<>(); // {分类名, 金额}

    public PieChartPanel() {
        setBackground(Color.WHITE);
        setDoubleBuffered(true);
        setPreferredSize(new Dimension(420, 280));
    }

    public void setData(List<Object[]> d) {
        this.data = d;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(UiTheme.SMALL);
        FontMetrics fm = g2.getFontMetrics();

        double total = 0;
        for (Object[] r : data) total += (double) r[1];
        if (total <= 0) {
            g2.setColor(UiTheme.MUTED);
            String empty = "暂无数据";
            g2.drawString(empty, (getWidth() - fm.stringWidth(empty)) / 2, getHeight() / 2);
            return;
        }

        int size = Math.max(80, Math.min(getHeight() - 40, getWidth() / 2 - 30));
        int x = 20, y = (getHeight() - size) / 2;
        int start = 90;
        for (int i = 0; i < data.size(); i++) {
            double v = (double) data.get(i)[1];
            int angle = (int) Math.round(v / total * 360);
            if (i == data.size() - 1) angle = start + 270; // 补齐舍入误差，保证整圆闭合
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillArc(x, y, size, size, start, -angle);
            start -= angle;
        }

        // 右侧图例：色块 + 分类名 + 百分比 + 金额
        int lx = x + size + 24;
        int ly = Math.max(28, (getHeight() - data.size() * 24) / 2 + 12);
        for (int i = 0; i < data.size(); i++) {
            double v = (double) data.get(i)[1];
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillRect(lx, ly - 10, 12, 12);
            g2.setColor(UiTheme.TEXT);
            String text = String.format("%s  %.0f%%  (¥%.0f)", data.get(i)[0], v / total * 100, v);
            g2.drawString(text, lx + 18, ly);
            ly += 24;
        }
    }
}
