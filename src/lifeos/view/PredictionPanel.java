package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import lifeos.model.MonthlySpend;
import lifeos.service.PredictionService;

// 模块负责人：成员B（预测对比界面）；A/B 计算在 PredictionService（组长）。
public class PredictionPanel extends JPanel {
    private final PredictionService service = new PredictionService();
    private final JComboBox<Integer> horizon = new JComboBox<>(new Integer[]{3, 6, 12});
    private final JLabel aLabel = new JLabel();
    private final JLabel bLabel = new JLabel();
    private final JLabel interpret = new JLabel();
    private final JLabel explain = new JLabel();
    private final BarChartPanel chart = new BarChartPanel();

    public PredictionPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(UiTheme.BG);
        tb.add(new JLabel("预测未来:"));
        tb.add(horizon);
        tb.add(new JLabel("个月"));
        add(tb, BorderLayout.NORTH);

        JPanel nums = new JPanel(new GridLayout(1, 2, 10, 0));
        nums.setBackground(UiTheme.BG);
        nums.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 4, 12));
        aLabel.setFont(UiTheme.TITLE);
        aLabel.setForeground(UiTheme.ACCENT);
        bLabel.setFont(UiTheme.TITLE);
        bLabel.setForeground(new Color(22, 163, 74));
        nums.add(aLabel);
        nums.add(bLabel);

        interpret.setFont(UiTheme.BOLD);
        interpret.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 8, 12));
        explain.setFont(UiTheme.BASE);
        explain.setForeground(Color.DARK_GRAY);
        explain.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 12, 0, 12));
        explain.setText("<html>A=按你已登记的订阅，算未来几个月将扣多少（确定）；"
            + "B=按你过去几个月的实际花费，推测未来几个月（趋势）。对比两者看差异。</html>");

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiTheme.BG);
        top.add(explain, BorderLayout.NORTH);
        top.add(nums, BorderLayout.CENTER);
        top.add(interpret, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UiTheme.BG);
        center.add(top, BorderLayout.NORTH);
        JPanel cw = new JPanel(new BorderLayout());
        cw.setBackground(UiTheme.BG);
        cw.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 10, 10, 10));
        cw.add(new JLabel("深色=历史实际  浅色=未来预测"), BorderLayout.NORTH);
        cw.add(chart, BorderLayout.CENTER);
        center.add(cw, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        horizon.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        int months = (Integer) horizon.getSelectedItem();
        double a = service.planTotal(months);
        Double b = service.regressionTotal(months);
        aLabel.setText(String.format("A 已登记订阅 ¥ %.0f", a));
        bLabel.setText(b == null ? "B 历史趋势 数据不足" : String.format("B 历史趋势 ¥ %.0f", b));
        interpret.setText(service.interpret(b, a));

        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        List<MonthlySpend> hist = service.history();
        for (MonthlySpend m : hist) {
            labels.add(m.getYm().substring(2));
            values.add(m.getAmount());
        }
        int forecastFrom = values.size();
        List<Double> fut = service.futureMonthly(months);
        for (int i = 0; i < fut.size(); i++) {
            labels.add(YearMonth.now().plusMonths(i + 1).toString().substring(2));
            values.add(fut.get(i));
        }
        chart.setData(labels, values, forecastFrom);
    }
}