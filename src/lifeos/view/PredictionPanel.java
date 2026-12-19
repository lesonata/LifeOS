package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import lifeos.model.MonthlySpend;
import lifeos.service.PredictionService;

// 模块负责人：张佳乐（组长 / 预测对比模块界面）
// A/B 双口径计算在 PredictionService；柱状图复用陈创川维护的 BarChartPanel。
public class PredictionPanel extends JPanel {
    private final PredictionService service = new PredictionService();
    private final JComboBox<Integer> horizon = new JComboBox<>(new Integer[]{3, 6, 12});
    private final JLabel aVal = new JLabel("¥ 0");
    private final JLabel bVal = new JLabel("数据不足");
    private final JLabel interpret = new JLabel();
    private final JLabel legend = new JLabel();
    private final BarChartPanel chart = new BarChartPanel();

    public PredictionPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // 工具栏
        JPanel topCard = UiTheme.cardPanel();
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        left.setBackground(UiTheme.CARD);
        horizon.setFont(UiTheme.BASE);
        JButton refresh = UiTheme.primaryButton("重新计算");
        left.add(new JLabel("预测未来："));
        left.add(horizon);
        left.add(new JLabel("个月"));
        left.add(refresh);
        topCard.add(left, BorderLayout.WEST);
        topCard.add(UiTheme.hintLabel("仅使用已结束的完整日历月做趋势拟合，避免本月未扣完费影响趋势"), BorderLayout.EAST);

        // A/B 对比指标卡
        JPanel kpis = new JPanel(new GridLayout(1, 2, 12, 0));
        kpis.setBackground(UiTheme.BG);
        kpis.add(UiTheme.kpiCard("A 计划估算（按已登记订阅）", aVal, UiTheme.ACCENT, "从下个月起的完整月份计划支出"));
        kpis.add(UiTheme.kpiCard("B 未来趋势（一元线性回归）", bVal, UiTheme.SUCCESS, "基于已完成历史月份的推算序列"));

        // 解释卡片
        JPanel tipCard = UiTheme.cardPanel();
        interpret.setFont(UiTheme.BOLD);
        interpret.setForeground(UiTheme.TEXT);
        tipCard.add(interpret, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setBackground(UiTheme.BG);
        north.add(topCard, BorderLayout.NORTH);
        north.add(kpis, BorderLayout.CENTER);
        north.add(tipCard, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        // 图表卡片
        JPanel chartCard = UiTheme.cardPanel();
        JPanel cHead = new JPanel(new BorderLayout());
        cHead.setBackground(UiTheme.CARD);
        cHead.add(UiTheme.sectionTitle("历史推算与未来预测对比图"), BorderLayout.WEST);
        legend.setFont(UiTheme.SMALL);
        legend.setForeground(UiTheme.MUTED);
        cHead.add(legend, BorderLayout.EAST);
        chartCard.add(cHead, BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);
        add(chartCard, BorderLayout.CENTER);

        horizon.addActionListener(e -> load());
        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        int months = (Integer) horizon.getSelectedItem();
        double a = service.planTotal(months);
        Double b = service.regressionTotal(months);
        aVal.setText(String.format("¥ %.0f", a));
        bVal.setText(b == null ? "数据不足" : String.format("¥ %.0f", b));
        interpret.setText("对比说明：" + service.interpret(b, a));
        legend.setText(b == null ? "深蓝 = 历史推算   浅蓝 = 计划估算（B 数据不足）"
                                 : "深蓝 = 历史推算   浅蓝 = 趋势预测");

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
