package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import lifeos.service.StatsService;

// 模块负责人：陈创川（图表显示 / 分类占比环形图 + 支出趋势柱状图）
// 数据由订阅周期自动推算（截至今天，结束日后不再计入）。
public class ChartsPanel extends JPanel {
    private final StatsService service = new StatsService();
    private final PieChartPanel pie = new PieChartPanel();
    private final BarChartPanel bar = new BarChartPanel();
    private final JComboBox<String> gran = new JComboBox<>(new String[]{"按月", "按3个月", "按6个月"});

    public ChartsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topCard = UiTheme.cardPanel();
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        controls.setBackground(UiTheme.CARD);
        gran.setFont(UiTheme.BASE);
        JButton refresh = UiTheme.primaryButton("刷新图表");
        controls.add(new JLabel("趋势粒度："));
        controls.add(gran);
        controls.add(refresh);
        topCard.add(controls, BorderLayout.CENTER);
        topCard.add(UiTheme.hintLabel("图表统计近 12 个月截至今天的订阅扣费估算"), BorderLayout.SOUTH);
        add(topCard, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 10, 0));
        grid.setBackground(UiTheme.BG);

        JPanel p1 = UiTheme.cardPanel();
        p1.add(UiTheme.sectionTitle("分类占比（近 12 个月）"), BorderLayout.NORTH);
        p1.add(pie, BorderLayout.CENTER);

        JPanel p2 = UiTheme.cardPanel();
        p2.add(UiTheme.sectionTitle("支出趋势（近 12 个月）"), BorderLayout.NORTH);
        p2.add(bar, BorderLayout.CENTER);

        grid.add(p1);
        grid.add(p2);
        add(grid, BorderLayout.CENTER);

        gran.addActionListener(e -> load());
        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private int bucket() {
        switch (gran.getSelectedIndex()) {
            case 1: return 3;
            case 2: return 6;
            default: return 1;
        }
    }

    private void load() {
        pie.setData(service.categoryDerived(12));
        List<Object[]> agg = service.aggregate(service.monthlyDerived(12), bucket());
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (Object[] r : agg) {
            String raw = (String) r[0];
            if (raw.contains("~")) {
                String[] parts = raw.split("~");
                labels.add(parts[0].substring(2) + "~" + parts[1].substring(2));
            } else {
                labels.add(raw.substring(2));
            }
            values.add((double) r[1]);
        }
        bar.setData(labels, values, Integer.MAX_VALUE);
    }
}
