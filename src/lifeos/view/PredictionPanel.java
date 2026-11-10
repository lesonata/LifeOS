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
    private final JLabel legend = new JLabel();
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
        explain.setText("<html>A：按已登记订阅及当前价格估算，从下个月起的完整月份计划，并非确定扣款。<br>"
            + "B：对历史订阅推算数据做趋势回归，不是手填实际账单；<br>"
            + "仅使用已结束的完整日历月，不足 3 个月不做回归。</html>");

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
        cw.add(legend, BorderLayout.NORTH);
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
        aLabel.setText(String.format("A 计划估算 ¥ %.0f", a));
        bLabel.setText(b == null ? "B 未来趋势 数据不足" : String.format("B 未来趋势 ¥ %.0f", b));
        String message = service.interpret(b, a).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        interpret.setText("<html>估算对比（仅供参考）：<br>"
            + message.replace("；", "；<br>").replace("，", "，<br>").replace("\n", "<br>") + "</html>");
        legend.setText(b == null ? "深色=历史推算  浅色=计划估算（B 数据不足）"
            : "深色=历史推算  浅色=未来趋势");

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