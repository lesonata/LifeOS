package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import lifeos.service.StatsService;

// 模块负责人：陈创川（费用统计模块 / 分类/月度/年度三维统计界面）
// 月度统计展示完整近 12 个月，自动推算为主，手动登记过的月份会覆盖对应月份并标明来源。
public class StatsPanel extends JPanel {
    private final StatsService service = new StatsService();
    private final JComboBox<String> dim = new JComboBox<>(new String[]{"月度", "分类", "年度"});
    private final JTextField year = new JTextField(String.valueOf(LocalDate.now().getYear()), 6);
    private final JLabel totalVal = new JLabel("¥ 0.00");
    private final JLabel countVal = new JLabel("0");
    private final JLabel avgVal = new JLabel("¥ 0.00");
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"维度", "金额", "来源"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public StatsPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // 工具栏卡片
        JPanel topCard = UiTheme.cardPanel();
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        controls.setBackground(UiTheme.CARD);
        dim.setFont(UiTheme.BASE);
        year.setFont(UiTheme.BASE);
        JButton refresh = UiTheme.primaryButton("刷新统计");
        controls.add(new JLabel("统计维度："));
        controls.add(dim);
        controls.add(new JLabel("年份（年度统计用）："));
        controls.add(year);
        controls.add(refresh);
        topCard.add(controls, BorderLayout.NORTH);
        topCard.add(UiTheme.hintLabel("月度统计固定展示近 12 个月（本月仅统计截至今日已到期扣费）；手动登记过的月份会自动覆盖并标记“手动登记”。"),
            BorderLayout.SOUTH);

        // 汇总指标卡片
        JPanel kpis = new JPanel(new GridLayout(1, 3, 12, 0));
        kpis.setBackground(UiTheme.BG);
        kpis.add(UiTheme.kpiCard("当前维度合计", totalVal, UiTheme.ACCENT, null));
        kpis.add(UiTheme.kpiCard("统计项数", countVal, UiTheme.SUCCESS, null));
        kpis.add(UiTheme.kpiCard("单项平均", avgVal, UiTheme.WARNING, null));

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setBackground(UiTheme.BG);
        north.add(topCard, BorderLayout.NORTH);
        north.add(kpis, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        // 表格卡片
        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("统计明细"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        dim.addActionListener(e -> load());
        refresh.addActionListener(e -> load());
        year.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        double total = 0;
        int count = 0;
        String d = (String) dim.getSelectedItem();
        if ("分类".equals(d)) {
            year.setEnabled(false);
            model.setColumnIdentifiers(new Object[]{"分类", "月均成本", "说明"});
            for (Object[] r : service.byCategory()) {
                model.addRow(new Object[]{r[0], String.format("¥ %.2f", r[1]), "当前生效订阅折算"});
                total += (double) r[1];
                count++;
            }
        } else if ("月度".equals(d)) {
            year.setEnabled(false);
            model.setColumnIdentifiers(new Object[]{"月份", "支出金额", "数据来源"});
            for (Object[] r : service.byMonthDetailed()) {
                model.addRow(new Object[]{r[0], String.format("¥ %.2f", r[1]), r[2]});
                total += (double) r[1];
                count++;
            }
        } else {
            year.setEnabled(true);
            model.setColumnIdentifiers(new Object[]{"年份", "支出金额", "说明"});
            try {
                int y = Integer.parseInt(year.getText().trim());
                total = service.byYear(y);
                count = 1;
                model.addRow(new Object[]{y, String.format("¥ %.2f", total), "有手动记录优先汇总，否则按订阅推算"});
            } catch (IllegalArgumentException e) {
                model.addRow(new Object[]{"年份须为 1~9999 的整数", "-", "-"});
            }
        }
        totalVal.setText(String.format("¥ %.2f", total));
        countVal.setText(count + " 项");
        avgVal.setText(String.format("¥ %.2f", count > 0 ? total / count : 0));
    }
}
