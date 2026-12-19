package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.YearMonth;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.MonthlySpend;
import lifeos.service.SpendService;
import lifeos.service.StatsService;

// 模块负责人：成员B（月度支出界面）
// 顶部展示当前月"已支出(实际)"与"计划扣费(估算)"两个模块；支持删除某月记录。
public class SpendPanel extends JPanel {
    private final SpendService service = new SpendService();
    private final StatsService statsService = new StatsService();
    private final Runnable refreshTotal;
    private final JTextField ym = new JTextField(YearMonth.now().toString(), 8);
    private final JTextField amount = new JTextField(8);
    private final JTextField note = new JTextField(12);
    private final JLabel actualLabel = new JLabel();
    private final JLabel planLabel = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"月份", "实际总支出", "备注"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public SpendPanel(Runnable refreshTotal) {
        this.refreshTotal = refreshTotal;
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        // 当前月两个模块
        JPanel cards = new JPanel(new GridLayout(1, 2, 10, 0));
        cards.setBackground(UiTheme.BG);
        cards.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 6, 12));
        actualLabel.setFont(UiTheme.BOLD);
        actualLabel.setForeground(new Color(22, 163, 74));
        planLabel.setFont(UiTheme.BOLD);
        planLabel.setForeground(UiTheme.ACCENT);
        cards.add(actualLabel);
        cards.add(planLabel);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton save = UiTheme.actionButton("保存");
        JButton del = UiTheme.actionButton("删除");
        bar.add(new JLabel("月份(yyyy-MM):")); bar.add(ym);
        bar.add(new JLabel("金额:")); bar.add(amount);
        bar.add(new JLabel("备注:")); bar.add(note);
        bar.add(save); bar.add(del);

        JPanel north = new JPanel(new BorderLayout());
        north.setBackground(UiTheme.BG);
        north.add(cards, BorderLayout.NORTH);
        north.add(bar, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        save.addActionListener(e -> doSave());
        del.addActionListener(e -> doDelete());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        for (MonthlySpend m : service.list())
            model.addRow(new Object[]{m.getYm(), String.format("%.2f", m.getAmount()), m.getNote()});
        YearMonth now = YearMonth.now();
        Double actual = service.currentActual();
        actualLabel.setText(now + " 已支出(实际): " + (actual == null ? "未填写" : String.format("¥ %.2f", actual)));
        planLabel.setText(now + " 计划扣费(估算): " + String.format("¥ %.2f", statsService.planForMonth(now)));
    }

    private void doSave() {
        try {
            double a = Double.parseDouble(amount.getText().trim());
            service.save(ym.getText().trim(), a, note.getText());
            amount.setText("");
            note.setText("");
            load();
            refreshTotal.run();
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "金额必须是数字", "错误", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doDelete() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择要删除的月份"); return; }
        String ymSel = (String) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "确认删除 " + ymSel + " 的支出记录?", "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        try {
            service.delete(ymSel);
            load();
            refreshTotal.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}
