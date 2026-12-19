package lifeos.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import lifeos.service.StatsService;

// 模块负责人：成员B（图表页 / 饼图+柱状图 / 按月/3月/6月粒度）
// 数据由订阅自动推算（含已取消订阅结束日前的费用）。
public class ChartsPanel extends JPanel {
    private final StatsService service = new StatsService();
    private final PieChartPanel pie = new PieChartPanel();
    private final BarChartPanel bar = new BarChartPanel();
    private final JComboBox<String> gran = new JComboBox<>(new String[]{"按月", "按3个月", "按6个月"});

    public ChartsPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(UiTheme.BG);
        JButton refresh = UiTheme.actionButton("刷新");
        tb.add(new JLabel("粒度:"));
        tb.add(gran);
        tb.add(refresh);
        add(tb, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 10, 0));
        grid.setBackground(UiTheme.BG);
        grid.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JPanel p1 = new JPanel(new BorderLayout());
        p1.setBackground(UiTheme.BG);
        p1.add(new JLabel("分类占比（近12个月）"), BorderLayout.NORTH);
        p1.add(pie, BorderLayout.CENTER);
        JPanel p2 = new JPanel(new BorderLayout());
        p2.setBackground(UiTheme.BG);
        p2.add(new JLabel("支出趋势（近12个月）"), BorderLayout.NORTH);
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