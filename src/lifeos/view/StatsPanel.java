package lifeos.view;

import java.awt.BorderLayout;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.service.StatsService;

// 模块负责人：成员B（费用统计界面 / 分类/月/年 三维）
public class StatsPanel extends JPanel {
    private final StatsService service = new StatsService();
    private final JComboBox<String> dim = new JComboBox<>(new String[]{"分类", "月度", "年度"});
    private final JTextField year = new JTextField(String.valueOf(LocalDate.now().getYear()), 6);
    private final JLabel totalLabel = new JLabel("合计: 0.00");
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"维度", "金额"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public StatsPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton refresh = UiTheme.actionButton("刷新");
        bar.add(new JLabel("统计维度:")); bar.add(dim);
        bar.add(new JLabel("年份:")); bar.add(year);
        bar.add(refresh);
        bar.add(totalLabel);
        JLabel hint = new JLabel("<html>月度/年度：优先汇总已登记实际支出；<br>"
            + "无实际记录时按订阅推算，历史推算截至今天。</html>");
        hint.setFont(UiTheme.BASE);
        hint.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 12, 6, 12));
        JPanel north = new JPanel(new BorderLayout());
        north.setBackground(UiTheme.BG);
        north.add(bar, BorderLayout.NORTH);
        north.add(hint, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        dim.addActionListener(e -> load());
        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        double total = 0;
        String d = (String) dim.getSelectedItem();
        if ("分类".equals(d)) {
            model.setColumnIdentifiers(new Object[]{"分类", "月均成本"});
            for (Object[] r : service.byCategory()) {
                model.addRow(new Object[]{r[0], String.format("%.2f", r[1])});
                total += (double) r[1];
            }
        } else if ("月度".equals(d)) {
            model.setColumnIdentifiers(new Object[]{"月份", "支出"});
            for (Object[] r : service.byMonth()) {
                model.addRow(new Object[]{r[0], String.format("%.2f", r[1])});
                total += (double) r[1];
            }
        } else {
            model.setColumnIdentifiers(new Object[]{"年份", "支出"});
            try {
                int y = Integer.parseInt(year.getText().trim());
                total = service.byYear(y);
                model.addRow(new Object[]{y, String.format("%.2f", total)});
            } catch (IllegalArgumentException e) {
                model.addRow(new Object[]{"年份须为 1~9999 的整数", "-"});
            }
        }
        totalLabel.setText(String.format("合计: %.2f", total));
    }
}