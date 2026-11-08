package lifeos.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

// 模块负责人：成员B（自绘饼图 / Graphics2D / 双缓冲）
public class PieChartPanel extends JPanel {
    private static final Color[] PALETTE = {
        new Color(37, 99, 235), new Color(22, 163, 74), new Color(234, 88, 12),
        new Color(147, 51, 234), new Color(220, 38, 38), new Color(13, 148, 136)
    };
    private List<Object[]> data = new ArrayList<>(); // {name, value}

    public PieChartPanel() {
        setBackground(Color.WHITE);
        setDoubleBuffered(true);
        setPreferredSize(new Dimension(400, 260));
    }

    public void setData(List<Object[]> d) {
        data = d;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(UiTheme.BASE);

        double total = 0;
        for (Object[] r : data) total += (double) r[1];
        if (total <= 0) {
            g2.setColor(Color.GRAY);
            g2.drawString("暂无数据", getWidth() / 2 - 30, getHeight() / 2);
            return;
        }

        int size = Math.min(getHeight() - 30, getWidth() / 2 - 20);
        int x = 15, y = (getHeight() - size) / 2;
        int start = 90;
        for (int i = 0; i < data.size(); i++) {
            double v = (double) data.get(i)[1];
            int angle = (int) Math.round(v / total * 360);
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillArc(x, y, size, size, start, -angle);
            start -= angle;
        }

        // 图例 + 百分比
        int lx = x + size + 25, ly = y + 10;
        for (int i = 0; i < data.size(); i++) {
            double v = (double) data.get(i)[1];
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillRect(lx, ly - 10, 12, 12);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(String.format("%s  %.0f%%", data.get(i)[0], v / total * 100), lx + 18, ly);
            ly += 22;
        }
    }
}