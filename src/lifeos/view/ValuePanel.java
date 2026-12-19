package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.service.SubscriptionService;
import lifeos.service.ValueService;

// 模块负责人：成员B（价值分析界面）；计算在 ValueService（组长）。
public class ValuePanel extends JPanel {
    private final ValueService valueService = new ValueService();
    private final SubscriptionService subService = new SubscriptionService();
    private final JComboBox<Subscription> combo = new JComboBox<>();
    private final JLabel spent = new JLabel();
    private final JLabel count = new JLabel();
    private final JLabel single = new JLabel();
    private final JLabel saving = new JLabel();
    private final JLabel conclusion = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"名称", "状态", "订阅期间次数", "单次成本估算", "理论折月节省"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private boolean loading = false; // 重新填充下拉框时暂停触发查询，避免重复访问数据库

    public ValuePanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(UiTheme.BG);
        tb.add(new JLabel("选择订阅:"));
        tb.add(combo);
        add(tb, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UiTheme.BG);
        JPanel cards = new JPanel(new GridLayout(2, 2, 10, 8));
        cards.setBackground(UiTheme.BG);
        cards.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 6, 12));
        for (JLabel l : new JLabel[]{spent, count, single, saving}) {
            l.setFont(UiTheme.BOLD);
            l.setForeground(UiTheme.ACCENT);
            cards.add(l);
        }
        conclusion.setFont(UiTheme.BOLD);
        conclusion.setForeground(new Color(220, 38, 38));
        conclusion.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 8, 12));
        JLabel hint = new JLabel("<html>扣费估算与次数均统计起始日至今天或结束日（取较早者）。<br>"
            + "理论节省按当前价格折算，不是退款，不保证未来实际节省。<br>"
            + "单次成本 20 元仅为简易参考，不代表客观性价比；请人工核对使用记录。</html>");
        hint.setFont(UiTheme.BASE);
        hint.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 12, 0, 12));
        saving.setToolTipText("理论折月/折年节省按当前价格折算，不是退款，也不保证未来实际节省。");
        table.setToolTipText("单次成本为订阅期间的扣费估算除以记录次数；理论节省按当前价格折算，不是退款，也不保证未来实际节省。");
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiTheme.BG);
        top.add(hint, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        top.add(conclusion, BorderLayout.SOUTH);
        center.add(top, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(UiTheme.BASE);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object v, int i, boolean sel, boolean foc) {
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
                r.sub.getName(), status(r.sub), r.count,
                r.singleCost == null ? "暂无期间记录" : String.format("%.2f", r.singleCost),
                String.format("%.2f", r.monthlySaving)
            });
        }
        loadSelected();
    }

    private String status(Subscription s) {
        if (s.isEnded()) return "已结束";
        if (s.getStartDate().isAfter(LocalDate.now())) return "未开始";
        return s.isActive() ? "生效" : "未启用";
    }

    private void loadSelected() {
        Subscription s = (Subscription) combo.getSelectedItem();
        if (s == null) {
            spent.setText("");
            count.setText("");
            single.setText("");
            saving.setText("");
            conclusion.setText("暂无订阅");
            return;
        }
        ValueService.ValueRow r = valueService.analyze(s);
        spent.setText(String.format("累计扣费估算 ¥ %.2f", r.totalSpent));
        count.setText("订阅期间次数 " + r.count);
        single.setText(r.singleCost == null ? "单次成本估算 暂无期间记录" : String.format("单次成本估算 ¥ %.2f", r.singleCost));
        saving.setText(String.format("<html>理论折月节省 ¥ %.2f<br>理论折年节省 ¥ %.2f</html>", r.monthlySaving, r.yearlySaving));
        String state = status(s);
        if ("已结束".equals(state)) conclusion.setText("提示: 该订阅已结束，仅展示订阅期间的扣费估算与记录。");
        else if ("未开始".equals(state)) conclusion.setText("提示: 该订阅尚未开始，暂无期间使用情况可评价。");
        else if ("未启用".equals(state)) conclusion.setText("提示: 该订阅未启用，请核对状态与使用记录。");
        else if (r.singleCost == null) conclusion.setText("提示: 订阅期间暂无使用记录，请人工核对，不据此判断应取消。");
        else if (r.singleCost > 20) conclusion.setText("提示: 单次成本估算高于 20 元参考线，请结合记录与需求判断。");
        else conclusion.setText("提示: 单次成本估算未超过 20 元参考线，不代表客观性价比。");
    }
}