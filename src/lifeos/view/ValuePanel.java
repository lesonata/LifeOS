package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.List;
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
        new Object[]{"名称", "状态", "使用次数", "单次成本", "每月可省"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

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
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiTheme.BG);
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
        combo.addActionListener(e -> loadSelected());
        reload();
    }

    public void refresh() { reload(); }

    private void reload() {
        combo.removeAllItems();
        for (Subscription s : subService.list()) combo.addItem(s);
        model.setRowCount(0);
        for (ValueService.ValueRow r : valueService.ranking()) {
            model.addRow(new Object[]{
                r.sub.getName(), r.sub.isEnded() ? "已取消" : "生效", r.count,
                r.singleCost == null ? "未使用" : String.format("%.2f", r.singleCost),
                String.format("%.2f", r.monthlySaving)
            });
        }
        loadSelected();
    }

    private void loadSelected() {
        Subscription s = (Subscription) combo.getSelectedItem();
        if (s == null) return;
        ValueService.ValueRow r = valueService.analyze(s);
        spent.setText(String.format("累计支出 ¥ %.2f", r.totalSpent));
        count.setText("使用次数 " + r.count);
        single.setText(r.singleCost == null ? "单次成本 未使用" : String.format("单次成本 ¥ %.2f", r.singleCost));
        saving.setText(String.format("取消每月省 ¥ %.2f / 年省 ¥ %.2f", r.monthlySaving, r.yearlySaving));
        if (s.isEnded()) conclusion.setText("结论: 该订阅已取消/已结束，不再产生未来费用。");
        else if (r.singleCost == null) conclusion.setText("结论: 从未使用，建议取消，每月可省 ¥" + String.format("%.2f", r.monthlySaving));
        else if (r.singleCost > 20) conclusion.setText("结论: 单次成本偏高，可考虑取消。");
        else conclusion.setText("结论: 性价比尚可，建议保留。");
    }
}