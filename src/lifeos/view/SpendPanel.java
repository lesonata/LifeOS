package lifeos.view;

import java.awt.BorderLayout;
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

// 模块负责人：成员B（月度实际支出录入界面）
// 每月从支付账单抄一个总数即可，摩擦低、准确度高。
public class SpendPanel extends JPanel {
    private final SpendService service = new SpendService();
    private final JTextField ym = new JTextField(YearMonth.now().toString(), 8);
    private final JTextField amount = new JTextField(8);
    private final JTextField note = new JTextField(12);
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"月份", "实际总支出", "备注"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public SpendPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton save = UiTheme.actionButton("保存");
        bar.add(new JLabel("月份(yyyy-MM):")); bar.add(ym);
        bar.add(new JLabel("金额:")); bar.add(amount);
        bar.add(new JLabel("备注:")); bar.add(note);
        bar.add(save);
        add(bar, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        save.addActionListener(e -> doSave());
        load();
    }

    private void load() {
        model.setRowCount(0);
        for (MonthlySpend m : service.list())
            model.addRow(new Object[]{m.getYm(), String.format("%.2f", m.getAmount()), m.getNote()});
    }

    private void doSave() {
        try {
            double a = Double.parseDouble(amount.getText().trim());
            service.save(ym.getText().trim(), a, note.getText());
            amount.setText("");
            note.setText("");
            load();
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "金额必须是数字", "错误", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}