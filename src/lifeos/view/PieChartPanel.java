package lifeos.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

// 模块负责人：陈创川（图表显示 / 自绘环形图）
// 使用 Graphics2D 双缓冲绘制分类占比环形图（中心显示总金额）与自适应图例。
public class PieChartPanel extends JPanel {
    private static final Color[] PALETTE = {
        new Color(37, 99, 235), new Color(22, 163, 74), new Color(217, 119, 6),
        new Color(147, 51, 234), new Color(220, 38, 38), new Color(13, 148, 136)
    };
    private List<Object[]> data = new ArrayList<>(); // {分类名, 金额}

    public PieChartPanel() {
        setBackground(Color.WHITE);
        setDoubleBuffered(true);
        setPreferredSize(new Dimension(320, 260));
        setMinimumSize(new Dimension(240, 220));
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

        int w = getWidth();
        int h = getHeight();
        double total = 0;
        for (Object[] r : data) total += (double) r[1];
        if (total <= 0) {
            g2.setColor(UiTheme.MUTED);
            String empty = "暂无数据";
            g2.drawString(empty, (w - fm.stringWidth(empty)) / 2, h / 2);
            return;
        }

        // 先计算图例文字最大宽度，按面板宽高自适应“左右布局”或“上下布局”
        String[] legendTexts = new String[data.size()];
        int maxLegendTextW = 0;
        for (int i = 0; i < data.size(); i++) {
            double v = (double) data.get(i)[1];
            legendTexts[i] = String.format("%s  %.0f%%  (¥%.0f)", data.get(i)[0], v / total * 100, v);
            maxLegendTextW = Math.max(maxLegendTextW, fm.stringWidth(legendTexts[i]));
        }
        int legendBlockW = maxLegendTextW + 20;
        int lineH = 22;
        int gap = 18;
        int pad = 16;

        boolean sideBySide = (w - pad * 2 - gap - legendBlockW) >= 120;
        int size;
        int cx;
        int cy;
        int lx;
        int ly;

        if (sideBySide) {
            int availW = w - pad * 2 - gap - legendBlockW;
            int availH = h - pad * 2;
            size = Math.max(100, Math.min(availW, availH));
            int totalContentW = size + gap + legendBlockW;
            cx = (w - totalContentW) / 2;
            cy = (h - size) / 2;
            lx = cx + size + gap;
            ly = Math.max(pad + 12, (h - data.size() * lineH) / 2 + 12);
        } else {
            int availH = h - pad * 2 - gap - data.size() * lineH;
            size = Math.max(96, Math.min(w - pad * 2, availH));
            cx = (w - size) / 2;
            cy = pad;
            lx = Math.max(pad, (w - legendBlockW) / 2);
            ly = cy + size + gap + 8;
        }

        // 绘制外层各分类扇区
        int start = 90;
        for (int i = 0; i < data.size(); i++) {
            double v = (double) data.get(i)[1];
            int angle = (int) Math.round(v / total * 360);
            if (i == data.size() - 1) angle = Math.max(0, start + 270); // 补齐舍入误差，保证整圆闭合
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillArc(cx, cy, size, size, start, -angle);
            start -= angle;
        }

        // 中间挖空形成环形图，并居中显示总金额
        int holeSize = (int) Math.round(size * 0.58);
        int hx = cx + (size - holeSize) / 2;
        int hy = cy + (size - holeSize) / 2;
        g2.setColor(Color.WHITE);
        g2.fillOval(hx, hy, holeSize, holeSize);

        int centerX = cx + size / 2;
        int centerY = cy + size / 2;
        String totalTitle = "总计";
        String totalText = String.format("¥ %.0f", total);

        g2.setFont(UiTheme.SMALL);
        FontMetrics smallFm = g2.getFontMetrics();
        g2.setColor(UiTheme.MUTED);
        g2.drawString(totalTitle, centerX - smallFm.stringWidth(totalTitle) / 2, centerY - 6);

        int fontSize = holeSize >= 100 ? 16 : 13;
        Font totalFont = new Font("Microsoft YaHei", Font.BOLD, fontSize);
        g2.setFont(totalFont);
        FontMetrics totalFm = g2.getFontMetrics();
        if (totalFm.stringWidth(totalText) > holeSize - 10) {
            g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 11));
            totalFm = g2.getFontMetrics();
        }
        g2.setColor(UiTheme.TEXT);
        g2.drawString(totalText, centerX - totalFm.stringWidth(totalText) / 2, centerY + totalFm.getAscent() - 1);

        // 绘制图例：色块 + 分类名 + 百分比 + 金额
        g2.setFont(UiTheme.SMALL);
        for (int i = 0; i < data.size(); i++) {
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillRect(lx, ly - 10, 12, 12);
            g2.setColor(UiTheme.TEXT);
            g2.drawString(legendTexts[i], lx + 18, ly);
            ly += lineH;
        }
    }
}
