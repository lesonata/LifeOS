package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.YearMonth;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import lifeos.model.MonthlySpend;
import lifeos.service.SpendService;
import lifeos.service.StatsService;

// 模块负责人：陈创川（月度支出模块 / 界面）
// 展示本月“已支出(已到期)”“待支出(未到期)”“本月预计合计”三张卡片；
// 提供“填入已扣费 / 填入本月预计”快捷按钮，避免用户自己手算金额。
public class SpendPanel extends JPanel {
    private final SpendService service = new SpendService();
    private final StatsService statsService = new StatsService();
    private final Runnable refreshTotal;
    private final JTextField ym = new JTextField(YearMonth.now().toString(), 8);
    private final JTextField amount = new JTextField(8);
    private final JTextField note = new JTextField(14);
    private final JLabel spentVal = new JLabel("¥ 0.00");
    private final JLabel upcomingVal = new JLabel("¥ 0.00");
    private final JLabel planVal = new JLabel("¥ 0.00");
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"月份", "手动登记金额", "备注"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public SpendPanel(Runnable refreshTotal) {
        this.refreshTotal = refreshTotal;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // 顶部 3 张当月收支卡片
        YearMonth now = YearMonth.now();
        JPanel kpis = new JPanel(new GridLayout(1, 3, 12, 0));
        kpis.setBackground(UiTheme.BG);
        kpis.add(UiTheme.kpiCard(now + " 已支出（截至今日）", spentVal, UiTheme.SUCCESS, "本月已到期扣费的订阅"));
        kpis.add(UiTheme.kpiCard(now + " 待支出（尚未到期）", upcomingVal, UiTheme.WARNING, "今天之后到月末的续费"));
        kpis.add(UiTheme.kpiCard(now + " 预计总支出", planVal, UiTheme.ACCENT, "已支出 + 待支出"));

        // 录入与快捷填入卡片
        JPanel formCard = UiTheme.cardPanel();
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row1.setBackground(UiTheme.CARD);
        ym.setFont(UiTheme.BASE);
        amount.setFont(UiTheme.BASE);
        note.setFont(UiTheme.BASE);
        JButton save = UiTheme.primaryButton("保存登记");
        JButton del = UiTheme.dangerButton("删除选中");
        row1.add(new JLabel("月份(yyyy-MM)：")); row1.add(ym);
        row1.add(new JLabel("金额：")); row1.add(amount);
        row1.add(new JLabel("备注：")); row1.add(note);
        row1.add(save);
        row1.add(del);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row2.setBackground(UiTheme.CARD);
        JButton fillSpent = UiTheme.successButton("一键填入该月已扣费");
        JButton fillPlan = UiTheme.secondaryButton("一键填入该月预计总额");
        row2.add(fillSpent);
        row2.add(fillPlan);
        row2.add(UiTheme.hintLabel("（手动登记是可选的：登记后会覆盖费用统计中对应月份的自动推算）"));

        JPanel formBody = new JPanel(new GridLayout(2, 1, 0, 6));
        formBody.setBackground(UiTheme.CARD);
        formBody.add(row1);
        formBody.add(row2);
        formCard.add(UiTheme.sectionTitle("可选：手动登记月度账单（修正实际支出）"), BorderLayout.NORTH);
        formCard.add(formBody, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setBackground(UiTheme.BG);
        north.add(kpis, BorderLayout.NORTH);
        north.add(formCard, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        // 历史手动登记表
        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("已手动登记的月度记录"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        save.addActionListener(e -> doSave());
        del.addActionListener(e -> doDelete());
        fillSpent.addActionListener(e -> autoFill(false));
        fillPlan.addActionListener(e -> autoFill(true));
        load();
    }

    public void refresh() { load(); }

    private void autoFill(boolean fullPlan) {
        try {
            YearMonth target = YearMonth.parse(ym.getText().trim());
            double val = fullPlan ? statsService.planForMonth(target) : statsService.spentSoFarForMonth(target);
            amount.setText(String.format("%.2f", val));
            note.setText(fullPlan ? "按订阅预计总额填入" : "按已到期扣费填入");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "请先填写正确的月份格式（yyyy-MM）", "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void load() {
        model.setRowCount(0);
        for (MonthlySpend m : service.list()) {
            model.addRow(new Object[]{m.getYm(), String.format("¥ %.2f", m.getAmount()), m.getNote()});
        }
        YearMonth now = YearMonth.now();
        spentVal.setText(String.format("¥ %.2f", statsService.spentSoFarForMonth(now)));
        upcomingVal.setText(String.format("¥ %.2f", statsService.upcomingForMonth(now)));
        planVal.setText(String.format("¥ %.2f", statsService.planForMonth(now)));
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
            JOptionPane.showMessageDialog(this, "金额必须是数字", "输入有误", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "保存失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的月份");
            return;
        }
        String ymSel = (String) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "确认删除 " + ymSel + " 的手动登记记录？",
                "确认删除", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.delete(ymSel);
            load();
            refreshTotal.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "删除失败", JOptionPane.ERROR_MESSAGE);
        }
    }
}
