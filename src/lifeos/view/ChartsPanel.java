package lifeos.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import lifeos.service.StatsService;

// 模块负责人：成员B（图表页 / 饼图+柱状图）
public class ChartsPanel extends JPanel {
    private final StatsService service = new StatsService();
    private final PieChartPanel pie = new PieChartPanel();
    private final BarChartPanel bar = new BarChartPanel();

    public ChartsPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(UiTheme.BG);
        JButton refresh = UiTheme.actionButton("刷新");
        tb.add(refresh);
        add(tb, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 10, 0));
        grid.setBackground(UiTheme.BG);
        grid.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JPanel p1 = new JPanel(new BorderLayout());
        p1.setBackground(UiTheme.BG);
        p1.add(new JLabel("分类占比（月均成本）"), BorderLayout.NORTH);
        p1.add(pie, BorderLayout.CENTER);
        JPanel p2 = new JPanel(new BorderLayout());
        p2.setBackground(UiTheme.BG);
        p2.add(new JLabel("月度支出趋势"), BorderLayout.NORTH);
        p2.add(bar, BorderLayout.CENTER);
        grid.add(p1);
        grid.add(p2);
        add(grid, BorderLayout.CENTER);

        refresh.addActionListener(e -> load());
        load();
    }

    private void load() {
        pie.setData(service.byCategory());
        List<Object[]> m = service.byMonth();
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (Object[] r : m) {
            labels.add(((String) r[0]).substring(2)); // yy-MM
            values.add((double) r[1]);
        }
        bar.setData(labels, values, Integer.MAX_VALUE);
    }
}