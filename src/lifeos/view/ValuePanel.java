package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.service.SubscriptionService;
import lifeos.service.ValueService;

// 模块负责人：张佳乐（组长 / 价值分析模块界面）
// 业务计算逻辑在 ValueService；展示单次成本估算、理论节省及性价比排行。
public class ValuePanel extends JPanel {
    private final ValueService valueService = new ValueService();
    private final SubscriptionService subService = new SubscriptionService();
    private final JComboBox<Subscription> combo = new JComboBox<>();
    private final JLabel spentVal = new JLabel("¥ 0.00");
    private final JLabel countVal = new JLabel("0 次");
    private final JLabel singleVal = new JLabel("-");
    private final JLabel savingVal = new JLabel("¥ 0.00");
    private final JLabel conclusion = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"名称", "状态", "订阅期间次数", "单次成本估算", "理论折月节省"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private boolean loading = false; // 重新填充下拉框时暂停触发查询，避免重复访问数据库

    public ValuePanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // 顶部选择栏
        JPanel topCard = UiTheme.cardPanel();
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        left.setBackground(UiTheme.CARD);
        combo.setFont(UiTheme.BASE);
        left.add(new JLabel("查看订阅："));
        left.add(combo);
        topCard.add(left, BorderLayout.WEST);
        topCard.add(UiTheme.hintLabel("单次成本 20 元仅为简易参考线，不代表客观性价比"), BorderLayout.EAST);

        // 4 张 KPI 卡片
        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setBackground(UiTheme.BG);
        kpis.add(UiTheme.kpiCard("累计扣费估算", spentVal, UiTheme.ACCENT, "起始日至今日或结束日"));
        kpis.add(UiTheme.kpiCard("订阅期间使用次数", countVal, UiTheme.SUCCESS, "仅计入生效期间记录"));
        kpis.add(UiTheme.kpiCard("单次成本估算", singleVal, UiTheme.WARNING, "累计扣费 ÷ 使用次数"));
        kpis.add(UiTheme.kpiCard("理论折月节省", savingVal, UiTheme.DANGER, "已结束/未启用为 0"));

        // 提示条
        JPanel tipCard = UiTheme.cardPanel();
        conclusion.setFont(UiTheme.BOLD);
        conclusion.setForeground(UiTheme.TEXT);
        tipCard.add(conclusion, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setBackground(UiTheme.BG);
        north.add(topCard, BorderLayout.NORTH);
        north.add(kpis, BorderLayout.CENTER);
        north.add(tipCard, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        // 排行表格卡片
        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("订阅性价比排行（无记录排前，其余按单次成本从高到低）"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.setToolTipText("单次成本为订阅期间扣费估算除以记录次数；理论节省按当前价格折算，不是退款。");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object v, int i, boolean sel, boolean foc) {
                super.getListCellRendererComponent(list, v, i, sel, foc);
                if (v instanceof Subscription) setText(((Subscription) v).getName());
                return this;
            }
        });
        combo.addActionListener(e -> {
            if (!loading) loadSelected();
        });
        reload();
    }

    public void refresh() { reload(); }

    private void reload() {
        loading = true;
        try {
            combo.removeAllItems();
            for (Subscription s : subService.list()) combo.addItem(s);
        } finally {
            loading = false;
        }
        model.setRowCount(0);
        if (combo.getItemCount() == 0) {
            loadSelected();
            return;
        }
        for (ValueService.ValueRow r : valueService.ranking()) {
            model.addRow(new Object[]{
                r.sub.getName(),
                status(r.sub),
                r.count,
                r.singleCost == null ? "暂无期间记录" : String.format("¥ %.2f", r.singleCost),
                String.format("¥ %.2f", r.monthlySaving)
            });
        }
        loadSelected();
    }

    private String status(Subscription s) {
        if (!s.isActive()) return "未启用";
        if (s.isEnded()) return "已结束";
        if (s.getStartDate().isAfter(LocalDate.now())) return "未开始";
        return "生效中";
    }

    private void loadSelected() {
        Subscription s = (Subscription) combo.getSelectedItem();
        if (s == null) {
            spentVal.setText("-");
            countVal.setText("-");
            singleVal.setText("-");
            savingVal.setText("-");
            conclusion.setText("暂无订阅数据，请先到「订阅管理」添加订阅。");
            return;
        }
        ValueService.ValueRow r = valueService.analyze(s);
        spentVal.setText(String.format("¥ %.2f", r.totalSpent));
        countVal.setText(r.count + " 次");
        singleVal.setText(r.singleCost == null ? "暂无记录" : String.format("¥ %.2f", r.singleCost));
        savingVal.setText(String.format("¥ %.2f", r.monthlySaving));
        savingVal.setToolTipText(String.format("理论折年节省约 ¥ %.2f（按当前价格折算，并非退款）", r.yearlySaving));

        String state = status(s);
        if ("已结束".equals(state)) {
            conclusion.setForeground(UiTheme.MUTED);
            conclusion.setText("提示：该订阅已结束，仅展示订阅期间的扣费估算与使用记录，理论节省为 0。");
        } else if ("未开始".equals(state)) {
            conclusion.setForeground(UiTheme.MUTED);
            conclusion.setText("提示：该订阅尚未开始，暂无期间使用情况可评价。");
        } else if ("未启用".equals(state)) {
            conclusion.setForeground(UiTheme.MUTED);
            conclusion.setText("提示：该订阅未启用，请核对状态与使用记录。");
        } else if (r.singleCost == null) {
            conclusion.setForeground(UiTheme.WARNING);
            conclusion.setText("提示：订阅期间暂无使用记录，建议先补录使用情况后再判断是否续费。");
        } else if (r.singleCost > 20) {
            conclusion.setForeground(UiTheme.DANGER);
            conclusion.setText("提示：单次成本估算高于 20 元参考线，可结合实际需求考虑是否继续保留。");
        } else {
            conclusion.setForeground(UiTheme.SUCCESS);
            conclusion.setText("提示：单次成本估算未超过 20 元参考线（仅供参考，不代表客观性价比）。");
        }
    }
}
